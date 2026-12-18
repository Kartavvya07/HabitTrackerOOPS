package com.habittracker.app.ui;

/** Material icon code points shared with the original Flutter screens. */
enum Icon {
    ARROW_BACK(0xe092),
    CHEVRON_LEFT(0xe15e),
    CHEVRON_RIGHT(0xe15f),
    DARK_MODE_OUTLINED(0xef9f),
    LIGHT_MODE_OUTLINED(0xf162),
    ARCHIVE_OUTLINED(0xee82),
    UNARCHIVE_OUTLINED(0xf46e),
    BEACH_ACCESS_OUTLINED(0xeec6),
    BEACH_ACCESS_ROUNDED(0xf5b3),
    SETTINGS_OUTLINED(0xf36e),
    DASHBOARD(0xe1b1),
    DASHBOARD_OUTLINED(0xefa1),
    TIMER(0xe662),
    TIMER_OUTLINED(0xf44a),
    PERSON(0xe491),
    PERSON_OUTLINE(0xe497),
    ADD(0xe047),
    EDIT_OUTLINED(0xf00d),
    ASSIGNMENT_OUTLINED(0xee98),
    CALENDAR_TODAY_OUTLINED(0xef11),
    CALENDAR_MONTH_OUTLINED(0xf051f),
    CHECK_CIRCLE_OUTLINE(0xe15a),
    CHECK_CIRCLE(0xe159),
    CIRCLE_OUTLINED(0xef53),
    FITNESS_CENTER(0xe28d),
    BOOK_OUTLINED(0xeedf),
    WATER_DROP_OUTLINED(0xf0695),
    SELF_IMPROVEMENT(0xe56f),
    DIRECTIONS_RUN(0xe1dc),
    BEDTIME_OUTLINED(0xeecb),
    WORK_OUTLINE(0xe6f4),
    CODE(0xe176),
    RESTAURANT(0xe532),
    BOOKMARKS_OUTLINED(0xeee5),
    BAR_CHART_ROUNDED(0xf5a9),
    HISTORY(0xe314),
    PLAY_ARROW_ROUNDED(0xf00a0),
    PAUSE(0xe47c),
    STOP_OUTLINED(0xf3ea),
    RESTART_ALT(0xe531),
    BOOKMARK_ADD_OUTLINED(0xeee0),
    UNFOLD_MORE(0xe68e),
    SYNC(0xe62f),
    LANDSCAPE_OUTLINED(0xf14e),
    NOTIFICATIONS_OUTLINED(0xf237),
    BATTERY_ALERT(0xe0d0),
    DOWNLOAD_OUTLINED(0xeff2),
    UPLOAD_OUTLINED(0xf479),
    DELETE_OUTLINE(0xe1bb),
    INFO_OUTLINE(0xe33d),
    CHECK(0xe156),
    MORE_VERT(0xe404);

    final String glyph;

    Icon(int codePoint) {
        glyph = new String(Character.toChars(codePoint));
    }
}
