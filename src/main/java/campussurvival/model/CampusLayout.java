package campussurvival.model;

import java.util.List;

/** The five campus layouts, using the tile symbols defined by CampusPlan. */
enum CampusLayout {
    ORIGINAL("""
            #############################
            #KKKKCCCCCCC......QQQQQQQQQh#
            #KKKKCCCCCCC..hh..QQQQQQQQQh#
            #hh..CCCCCCC..hh..QQQQQQQQQh#
            #hh..CCC1CCC......QQQQ3QQQQh#
            #................cccccccccc.#
            #.........hhhh...cccccccccc.#
            #..pppp..........cccWWWWccc.#
            #..pppp.........hcccWWWWccc.#
            S..,,,,..LLLLLh.hcccccccccc.#
            #..hhhh..LLLLLh..ccccccccppp#
            #..hhhh..LLLLLh...GGGGG.....#
            #........LL2LLh.h.GGGGG.....#
            #.......p.........GGGGG.hh..#
            #..hhhh.p........hGGXGG.hh..#
            #..hhhh...wwwww.............#
            #.....................hhhhh.#
            #...........................#
            #############################
            """),

    CROSS_CAMPUS("""
            #############################
            #....LLLLLhpQQQQQQQQQGGGGG..#
            #.pp.LLLLLhpQQQQQQQQQGGGGG..#
            #....LLLLLhpQQQQQQQQQGGGGG..#
            #....LL2LLhpQQQQ3QQQQGGXGG..#
            #,,,,......cccccccccc....,,.#
            #,hhhh.....cccccccccc....,,.#
            #..........cccWWWWccc.hhhh,.#
            #.......pp.cccWWWWccc....,,.#
            #..h....pp.cccccccccc.......#
            S..h.......cccccccccc..pppp.#
            #.....CCCCCCC........,......#
            #..hh.CCCCCCC..hhhhh.,......#
            #..hh.CCCCCCC....KKKK,..hh..#
            #.....CCC1CCC....KKKK,..hh..#
            #...........................#
            #.................hhhhhh....#
            #..hhhhh...ppp..............#
            #############################
            """),

    OPEN_COURTYARD("""
            #############################
            #..........pp..LLLLLhhGGGGGh#
            #..........pp..LLLLLhhGGGGGh#
            #..hhh..hhh....LLLLLhhGGGGGh#
            #..hhh..hhh....LL2LLhhGGXGGh#
            #....,,,,...................#
            #..pp,,,,...................#
            #.....CCCCCCC.,QQQQQQQQQhh..#
            #.....CCCCCCC.,QQQQQQQQQhh..#
            #.....CCCCCCC.,QQQQQQQQQhh..#
            S..pppCCC1CCC.,QQQQ3QQQQ....#
            #..,,,,........cccccccccc...#
            #..............cccccccccc...#
            #..KKKK.hh..hhhcccWWWWccch..#
            #..KKKK.hh.....cccWWWWccch..#
            #..............cccccccccch..#
            #..hh..hh....pppccchhhhcc...#
            #............ppp............#
            #############################
            """),

    GARDEN_CORRIDORS("""
            #############################
            #CCCCCCC..pppKKKKppp..GGGGGh#
            #CCCCCCC..pppKKKKppp..GGGGGh#
            #CCCCCCC..hhhhhh......GGGGGh#
            #CCC1CCC..............GGXGGh#
            #...........................#
            #....ppp....................#
            #..LLLLLh,..h.QQQQQQQQQ.....#
            S..LLLLLh,..h.QQQQQQQQQ.hh..#
            #..LLLLLh,..h.QQQQQQQQQ.hh..#
            #..LL2LLh,..h.QQQQ3QQQQ.....#
            #............cccccccccc.....#
            #........hhh.cccccccccc.....#
            #.pppp.......cccWWWWccc.pp..#
            #.pppp.......cccWWWWccc.pp..#
            #....h..hh...cccccccccc.....#
            #....h..hh...chhhhhcccc.hhh.#
            #...........................#
            #############################
            """),

    CAMPUS_LOOP("""
            #############################
            #KKKKppp...QQQQQQQQQ..ppp...#
            #KKKKppp...QQQQQQQQQ..ppp...#
            #..........QQQQQQQQQ........#
            #...h..h...QQQQ3QQQQ.hhhh...#
            #...h..h...ccccccccc.hhhh...#
            #..........cccccccccc.......#
            #..........ppccccccpp..,,...#
            S..CCCCCCC.cccWWWWccc.hhh...#
            #..CCCCCCC.cccWWWWccc.......#
            #..CCCCCCC.cccccccccc.......#
            #..CCC1CCC.cccccccccc.......#
            #........LLLLLh.pp..GGGGG...#
            #........LLLLLh.pp..GGGGG...#
            #..pppp..LLLLLh.....GGGGG...#
            #..pppp..LL2LLh.h...GGXGG...#
            #...............h.......hbh.#
            #hhhhhh.........h...........#
            #############################
            """);

    private final String grid;

    CampusLayout(String grid) {
        this.grid = grid;
    }

    char[][] tiles() {
        List<String> rows = grid.lines().toList();
        if (rows.size() != CampusGenerator.ROWS
                || rows.stream().anyMatch(row -> row.length() != CampusGenerator.COLS)) {
            throw new IllegalStateException("Unexpected campus dimensions for " + name());
        }
        return rows.stream().map(String::toCharArray).toArray(char[][]::new);
    }
}
