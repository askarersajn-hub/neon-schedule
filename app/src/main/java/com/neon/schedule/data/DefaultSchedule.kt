package com.neon.schedule.data

/** Расписание по умолчанию (повторяется каждую неделю). Пустые промежутки остаются пустыми. */
object DefaultSchedule {
    private const val T_ASAROV = "Асаров Мурат Музарапулы"
    private const val T_ZHAKINA = "Жакина Айнур Курмангалиевна"
    private const val T_MUKHARSKY = "Мухарский Дмитрий Васильевич"
    private const val T_ATAEV = "Атаев Ержан Курманович"
    private const val T_ILYASHEVA = "Ильяшева Гулжамал Ирановна"
    private const val T_BUZHANOVA = "Бужанова Гульзара Касымовна"
    private const val T_BIMURZIN = "Бимурзин Казыбек Еслямович"
    private const val T_SALIMOV = "Салимов Аргын Каиргалиулы"
    private const val T_RAKHIMZHANOV = "Рахимжанов Бауыржан Насипович"
    private const val T_KARYMSAKOV = "Карымсаков Жанат Жумабекулы"
    private const val T_ZHUSUPOVA = "Жусупова Раушан Курмангалиевна"

    private fun hm(h: Int, m: Int) = h * 60 + m

    private val slots = listOf(
        hm(8, 30) to hm(9, 20),
        hm(9, 30) to hm(10, 20),
        hm(10, 30) to hm(11, 20),
        hm(11, 30) to hm(12, 20),
        hm(12, 30) to hm(13, 20),
        hm(13, 40) to hm(14, 30),
        hm(14, 40) to hm(15, 30)
    )

    private fun l(
        day: Int,
        slot: Int,
        title: String,
        type: String,
        room: String,
        teacher: String,
        note: String = ""
    ): Lesson {
        val (s, e) = slots[slot - 1]
        return Lesson("d${day}_s$slot", day, s, e, title, type, room, teacher, note)
    }

    val lessons: List<Lesson> by lazy {
        listOf(
            // Понедельник
            l(1, 1, "Педагогика", "Л", "221", T_ASAROV, "корпус №4"),
            l(1, 2, "Әлеуметтану", "СПЗ", "304", T_ZHAKINA),
            l(1, 3, "Python Programming", "Л", "218", T_MUKHARSKY),
            l(1, 4, "Python Programming", "ЛЗ", "218", T_MUKHARSKY),
            l(1, 5, "Компьютерные сети", "Л", "502", T_ATAEV),
            l(1, 6, "Операцияларды зерттеу", "Л", "523", T_ILYASHEVA),

            // Вторник
            l(2, 1, "Компьютерные сети", "ЛЗ", "502", T_ATAEV),
            l(2, 2, "Орыс тілі (В1) 1", "СПЗ", "310", T_BUZHANOVA),
            l(2, 3, "Орыс тілі (В1) 1", "СПЗ", "310", T_BUZHANOVA),
            l(2, 6, "Қазақстан тарихы", "СПЗ", "625", T_BIMURZIN),

            // Среда
            l(3, 2, "Қазақстан тарихы", "Л", "101", T_SALIMOV),
            l(3, 3, "Қазақстан тарихы", "Л", "101", T_SALIMOV),
            l(3, 4, "Педагогика", "СПЗ", "106", T_ASAROV),

            // Четверг
            l(4, 3, "Ықтималдықтар теориясы және математикалық статистика", "СПЗ", "504", T_RAKHIMZHANOV),
            l(4, 4, "Ықтималдықтар теориясы және математикалық статистика", "СПЗ", "507/1", T_RAKHIMZHANOV),
            l(4, 5, "Операцияларды зерттеу", "ЛЗ", "505", T_ILYASHEVA),
            l(4, 6, "Операцияларды зерттеу", "ЛЗ", "501", T_ILYASHEVA),
            l(4, 7, "Орыс тілі (В1) 1", "СПЗ", "510/1", T_BUZHANOVA),

            // Пятница
            l(5, 1, "3D Modeling", "СПЗ", "228", T_KARYMSAKOV),
            l(5, 2, "3D Modeling", "ЛЗ", "228", T_KARYMSAKOV),
            l(5, 3, "3D Modeling", "ЛЗ", "228", T_KARYMSAKOV),
            l(5, 4, "Әлеуметтану", "Л", "610", T_ZHUSUPOVA)

            // Суббота и воскресенье — выходные
        )
    }
}
