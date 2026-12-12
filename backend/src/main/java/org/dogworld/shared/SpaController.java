package org.dogworld.shared;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Sends page addresses such as /emergency to the React app, so reloading a page works.
 * API paths and file names (anything with a dot) are left alone.
 */
@Controller
class SpaController {

    private static final String FIRST = "/{first:^(?!api$|actuator$)[^.]*$}";
    private static final String SECOND = FIRST + "/{second:[^.]*}";
    private static final String THIRD = SECOND + "/{third:[^.]*}";
    private static final String FOURTH = THIRD + "/{fourth:[^.]*}";

    @GetMapping({FIRST, SECOND, THIRD, FOURTH})
    String page() {
        return "forward:/index.html";
    }
}
