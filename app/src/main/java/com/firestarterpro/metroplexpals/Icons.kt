package com.firestarterpro.metroplexpals

/** Menu pictures, 12 x 12, one letter per colour. */
object Icons {
    private val colors = mapOf('k' to 0x1B1420, 'w' to 0xFFFFFF, 'r' to 0xE0483E, 'o' to 0xFF9A3C, 'y' to 0xFFD54A, 'g' to 0x5FB85A, 'b' to 0x3E8BE0, 'c' to 0x6FD3F2, 'p' to 0xFF4F8B, 'v' to 0x7A5CFF, 'n' to 0x8E6245, 't' to 0xE8B66B, 's' to 0xB0B4C0, 'd' to 0x4A4F60, 'e' to 0xF6EAD7)
    private fun art(vararg r: String): Px { val p = Px(12, 12); for ((y, row) in r.withIndex()) for ((x, ch) in row.withIndex()) colors[ch]?.let { p.p(x, y, rgb(it)) }; return p }

    private val taco = art("", "", "...grgyg....", "..rgyygrgg..", ".tttttttttt.", "tttttttttttt", "tttytttttytt", "tttttttttttt", "nnnnnnnnnnnn", "", "", "")
    val food = mapOf(
        Food.BREAKFAST_TACO to art("", "", "...yywyyw...", "..ywyyoyyy..", ".tttttttttt.", "tttttttttttt", "tttytttttytt", "tttttttttttt", "nnnnnnnnnnnn", "", "", ""),
        Food.TRUCK_TACO to taco,
        Food.KOLACHE to art("", "", "...ttttt....", "..ttttttttt.", ".ttttrrtttt.", ".tttrrrrttt.", ".tttrrprttt.", ".ttttrrtttt.", "..ttttttttn.", "...nnnnnn...", "", ""),
        Food.BRISKET to art("", "", "..nnnnnnn...", ".nkkkkkkknn.", ".nrrrrrrrkn.", ".nrrprrrrkn.", ".nrrrrprrkn.", ".nrrrrrrrkn.", ".neeeeeeekn.", "..nnnnnnnn..", "", ""),
        Food.SWEET_TEA to art(".......r....", "......r.....", "..wwwrwwww..", "..wcwwwwcw..", "..wooooyow..", "..woowooow..", "..wooooeow..", "...wowoow...", "...wooooow..", "...wooooow..", "...wwwwww...", ""),
        Food.RAMEN to art("...n....n...", "....n..n....", ".....nn.....", "..yyeyyegg..", ".yyyyyyyyyy.", "rrrrrrrrrrrr", "rwrwrwrwrwrw", "rrrrrrrrrrrr", ".rrrrrrrrrr.", "..rrrrrrrr..", "....rrrr....", ""),
        Food.CORNER_SNACK to art("", "..bbbbbbbb..", "..bwwwwwwb..", "..bwbbbbwb..", "..byyyyyyb..", "..byoyyoyb..", "..byyyyyyb..", "..byyoyyyb..", "..bbbbbbbb..", "..bwwwwwwb..", "..bbbbbbbb..", ""),
        Food.COFFEE to art("....w..w....", "...w..w.....", "....w..w....", "", "..eeeeeeee..", "..ennnnnneee", "..eeeeeeee.e", "..eeeeeeee.e", "..eeeeeeeee.", "...eeeeee...", ".ssssssssss.", ""))
    val feed = taco
    val play = art("", ".....rr.....", "...rrrrrr...", "..rrwwrrrr..", ".rrwwrrrrrr.", ".rrwrrrrrrr.", "wwwwwwwwwwww", ".bbbbbbbbbb.", "..bbbbbbbb..", "...bbbbbb...", ".....bb.....", "")
    val train = art("", "..ssssssss..", ".wwwwwwwwww.", ".wccwccwccw.", ".wccwccwccw.", ".wwwwwwwwww.", ".yyyyyyyyyy.", ".bbbbbbbbbb.", ".bwbbbbbbwb.", "..dd....dd..", "nnnnnnnnnnnn", "")
    val clean = art(".........n..", "........n...", ".......n....", "......n.....", ".....n......", "...yyy......", "..yyyyy...c.", ".yyyyyy.....", ".yoyyoy..c..", ".y.oy.y.....", "...........c", "")
    val sleep = art("", "....yyyy....", "..yyyy......", ".yyyy....www", ".yyy.......w", ".yyy......w.", ".yyy.....www", ".yyyy.......", "..yyyyy...y.", "...yyyyyyy..", ".....yyy....", "")
    val wake = art(".....y......", ".y...y...y..", "..y.....y...", "....yyy.....", "...yyyyy....", "yy.yyyyy.yy.", "...yyyyy....", "....yyy.....", "..y.....y...", ".y...y...y..", ".....y......", "")
    val manners = art("", ".....rrr....", "...rrrrr....", "..rrrrrr..o.", ".wwrrrrr.o..", ".wwrrrrr.ooo", ".wwrrrrr.o..", "..rrrrrr..o.", "...rrrrr....", ".....rrr....", "", "")
    val health = art("", "..pp...pp...", ".pppp.pppp..", "ppppppppppp.", "ppppwwppppp.", "ppwwwwwwppp.", "ppwwwwwwppp.", ".pppwwpppp..", "..pppppppp..", "...ppppp....", "....ppp.....", ".....p......")
    val focus = art("", "..dddddddd..", "..dccccccd..", "..dcbbcccd..", "..dccccccd..", "..dcbbbccd..", "..dccccccd..", "..dddddddd..", ".ssssssssss.", "ssssssssssss", "", "")
    val stats = art("", ".........gg.", ".........gg.", ".....yy..gg.", ".....yy..gg.", ".pp..yy..gg.", ".pp..yy..gg.", ".pp..yy..gg.", ".pp..yy..gg.", "wwwwwwwwwwww", "", "")
    val gear = art(".....ss.....", "..s.ssss.s..", ".ssssssssss.", "..ssssssss..", ".sssddddsss.", "ssssd..dssss", "ssssd..dssss", ".sssddddsss.", "..ssssssss..", ".ssssssssss.", "..s.ssss.s..", ".....ss.....")
    val lang = art("", "..bbbbbbb...", ".bwwbbbwwb..", ".bwwwbwwwb..", ".bbwwwwwbb..", ".bbbwwwbbb..", ".bbwwwwwbb..", ".bbbbwbbbb..", "..bbbbbbb...", ".....bb.....", "......b.....", "")
    val bell = art(".....yy.....", "....yyyy....", "...yywyyy...", "...ywyyyy...", "...yyyyyy...", "...yyyyyy...", "..yyyyyyyy..", ".yyyyyyyyyy.", ".oooooooooo.", ".....yy.....", "", "")
    val boot = art("", "..nnnnn.....", "..nttnn.....", "..nnttn.....", "..nttnn.....", "..nnnnn.....", "..nnnnnn....", "..nnnnnnnnn.", "..nnnnnnnnnn", "..kkkkkkkkkk", "..kk........", "")
    val buzz = art("", "c..dddddd..c", ".c.dwwwwd.c.", "c..dwwwwd..c", ".c.dwwwwd.c.", "c..dwwwwd..c", ".c.dwwwwd.c.", "c..dwwwwd..c", "...dddddd...", "....dssd....", "...dddddd...", "")
    val paw = art("", "...tt..tt...", "...tt..tt...", ".tt......tt.", ".tt..tt..tt.", "....tttt....", "...tttttt...", "..tttttttt..", "..tttttttt..", "...tt..tt...", "", "")
    val note = art("", "....cccccc..", "....cccccc..", "....c....c..", "....c....c..", "....c....c..", "....c....c..", "..ccc..ccc..", ".cccc.cccc..", ".ccc..ccc...", "", "")
    val egg = art("", ".....ee.....", "....eeee....", "...eeweee...", "..eewweeee..", "..eeeeeooe..", ".eeooeeooee.", ".eeooeeeeee.", ".eeeeeeoeee.", "..eeeeeeee..", "...eeeeee...", "")
    val cloud = art("", "", "....wwww....", "..wwwwwwww..", ".wwwwwwwwww.", "wwwwwwwwwwww", ".wwwwwwwwww.", "", "..b..b..b...", ".b..b..b....", "", "")
    val ranch = art("......y.....", "...yyyyy....", "", ".....rr.....", "...rrrrrr...", "..rrrrrrrr..", ".rrwrrrrwrr.", ".rrwwrrwwrr.", ".rrwrwwrwrr.", ".rrwwrrwwrr.", "gggggggggggg", "")
}
