package org.dogworld.config;

import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** A mocked JDBC connection that holds the given rows, and records what is written. */
final class FakeSettingsDatabase {

    final Connection connection = mock();
    final PreparedStatement insert = mock();
    final PreparedStatement createSecret = mock();

    FakeSettingsDatabase(List<SettingsTable.Setting> rows) throws SQLException {
        PreparedStatement select = mock();
        when(connection.prepareStatement(startsWith("select"))).thenReturn(select);
        when(connection.prepareStatement(startsWith("insert"))).thenReturn(insert);
        when(connection.prepareStatement(startsWith("update"))).thenReturn(createSecret);
        when(select.executeQuery()).thenAnswer(call -> results(rows));
        when(createSecret.executeUpdate()).thenReturn(1);
    }

    private static ResultSet results(List<SettingsTable.Setting> rows) throws SQLException {
        ResultSet results = mock();
        var next = new int[] {-1};
        when(results.next()).thenAnswer(call -> ++next[0] < rows.size());
        when(results.getString(1)).thenAnswer(call -> rows.get(next[0]).name());
        when(results.getString(2)).thenAnswer(call -> rows.get(next[0]).value());
        when(results.getBoolean(3)).thenAnswer(call -> rows.get(next[0]).encrypted());
        return results;
    }
}
