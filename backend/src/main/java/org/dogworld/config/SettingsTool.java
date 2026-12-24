package org.dogworld.config;

import java.io.BufferedReader;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;

/**
 * Lists and changes settings from the command line:
 *
 * <pre>
 * java -jar dogworld.jar settings list
 * java -jar dogworld.jar settings set NAME [--encrypt]      (the value is typed, or piped in)
 * </pre>
 */
public final class SettingsTool {

    static final String USAGE = "Use: settings list  |  settings set NAME [--encrypt]";

    /** Setting names are lower case words joined by dots and dashes, like dogworld.email.enabled. */
    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9-]*(\\.[a-z0-9][a-z0-9-]*)*");

    private SettingsTool() {
    }

    public static void run(String[] args) throws IOException, SQLException {
        var arguments = StartupArguments.read(System::getProperty, System::getenv);
        // Only the answer is wanted on screen, not the start-up notes of the libraries.
        LoggingSystem.get(SettingsTool.class.getClassLoader()).setLogLevel("ROOT", LogLevel.WARN);
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        try (Connection database = SettingsDatabase.open(arguments)) {
            run(args, new SettingsTable(database, new SettingsCipher(arguments.masterKey())), input, System.out);
        }
    }

    static void run(String[] args, SettingsTable table, BufferedReader input, PrintStream out)
            throws IOException, SQLException {
        if (asksForHelp(args)) {
            out.println(USAGE);
        } else if (args.length == 2 && args[1].equals("list")) {
            for (var setting : table.all()) {
                // A secret is never shown.
                String shown = setting.encrypted() && !setting.value().isEmpty() ? "(encrypted)" : setting.value();
                out.println(setting.name() + " = " + shown);
            }
        } else if (args.length >= 3 && args.length <= 4 && args[1].equals("set")) {
            boolean encrypt = args.length == 4 && args[3].equals("--encrypt");
            if (args.length == 4 && !encrypt) {
                throw new IllegalArgumentException(USAGE);
            }
            String name = args[2];
            // A new setting needs a migration that adds its row, so only existing names can be changed.
            // This also stops a mistyped option such as --help from being saved as a setting.
            if (!NAME.matcher(name).matches() || table.all().stream().noneMatch(s -> s.name().equals(name))) {
                throw new IllegalArgumentException("There is no setting called " + name
                        + ". Use 'settings list' to see them; a new one needs a migration that adds its row.");
            }
            // Read, not passed as an argument, so that it does not end up in the shell history.
            out.println("Value for " + args[2] + ":");
            String value = input.readLine();
            boolean encrypted = table.save(args[2], value == null ? "" : value.strip(), encrypt);
            out.println("Saved " + args[2] + (encrypted ? " (encrypted)." : ".") + " Restart the app to use it.");
        } else {
            throw new IllegalArgumentException(USAGE);
        }
    }

    private static boolean asksForHelp(String[] args) {
        return Arrays.stream(args).anyMatch(arg -> arg.equals("--help") || arg.equals("-h") || arg.equals("help"));
    }
}
