package com.radwan.raadpharmacy.data

import com.radwan.raadpharmacy.cloud.CloudTeamProfileRow
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlin.random.Random

/** Reproducible fictional records. Only dates depend on the first launch. */
internal object DemoLedger {
    fun id(key: String) = UUID.nameUUIDFromBytes("raad-demo/$key".toByteArray()).toString()
    val pharmacy = id("pharmacy")
    val team = listOf("أحمد", "رعد", "فؤاد").mapIndexed { i, name ->
        CloudTeamProfileRow(id("team/$i"), pharmacy, name, if (i == 1) "owner" else "staff")
    }

    private val names = listOf(
        "حيدر عدنان الجبوري", "قاسم فاضل حميد", "علي نزار العبيدي", "جاسم خليل ناصر", "ياسر وليد كريم",
        "حسن عبد الرزاق", "مصطفى طارق سالم", "سجاد واثق الساعدي", "فراس كاظم عبد", "حسين رياض حاتم",
        "كرار ماجد علي", "خالد منير الراوي", "أمير عادل سلمان", "باسم سعد الدليمي", "حمزة مهدي جبار",
        "زيد صباح محمود", "يوسف حيدر صالح", "رائد كامل عباس", "مهند ناظم خضير", "وسام شاكر حمود",
        "مروان أنور هاشم", "إبراهيم جاسم حسين", "منتظر سليم حامد", "سعد كريم التميمي", "نوفل صادق حسن",
        "مرتضى سامر محمد", "عمر ليث خليل", "عدنان حميد قاسم", "سيف حازم شهاب", "صباح عبد الكريم"
    )
    private val areas = listOf("حي الجامعة", "حي الربيع", "حي الأطباء", "المنصور", "حي النور",
        "حي السلام", "اليرموك", "العامرية", "حي الخضراء")
    private val locations = listOf("قرب السوق", "مقابل المخبز", "خلف المكتبة", "شارع المدارس",
        "الفرع الثالث", "بجوار الحديقة", "قرب ساحة الحي", "شارع المركز الصحي")
    private val balances = listOf(325,240,385,118,163,410,96,75,225,156,280,90,113,217,355,
        107,63,176,125,149,88,251,47,149,188,171,83,112,140,153)
    private val purchases = listOf("وصفة طبية", "مستلزمات عناية", "علاجات شهرية", "شرائط فحص السكر",
        "مستلزمات طبية", "وصفة العيادة", "مشتريات الصيدلية", "مستلزمات ضماد", "تجديد الوصفة",
        "فيتامينات", "علاجات ومستلزمات", "مستلزمات فحص منزلي")
    private val payments = listOf("تسديد نقدي", "دفعة من الحساب", "تسديد جزئي", "دفعة شهرية", "دفع بالبطاقة")
    fun create(now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()):
        Pair<List<Customer>, List<LedgerEntry>> {
        val random = Random(527194)
        val day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val midnight = day.atStartOfDay(zone).toInstant().toEpochMilli()
        fun time(daysAgo: Int): Long = day.minusDays(daysAgo.toLong())
            .atTime(random.nextInt(9, 21), random.nextInt(60)).atZone(zone).toInstant().toEpochMilli()
        val entries = mutableListOf<LedgerEntry>()
        val phones = mutableSetOf<String>()
        val customers = names.mapIndexed { i, name ->
            val phone = generateSequence {
                (if (i % 2 == 0) "0771" else "0770") + random.nextInt(100000, 1000000)
            }.first { phones.add(it) }
            val client = Customer(id("customer/$i"), name, phone, areas[i % areas.size],
                locations[(i * 3) % locations.size], createdAt = time(153 + random.nextInt(26)),
                createdByName = team[i % 3].displayName)
            // Every pair has a positive net amount. Distribute the exact remaining
            // balance across 4–6 visits so prior payments never close the account.
            val visits = 4 + i % 3
            var remaining = balances[i]
            val latest = if (i < 8) 0 else if (i < 22) 1 + (i - 8) / 2 else 10 + (i - 22) * 3
            val oldest = 136 + random.nextInt(15)
            repeat(visits) { visit ->
                val net = if (visit == visits - 1) remaining else
                    (remaining / (visits - visit) * random.nextInt(75, 126) / 100).coerceAtLeast(1)
                remaining -= net
                val paid = 5 * random.nextInt(3, 16)
                val purchase = net + paid
                val finalVisit = visit == visits - 1
                val reverse = finalVisit && i % 2 == 0
                val debt = purchases[(i * 5 + visit * 7) % purchases.size]
                val payment = payments[(i + visit) % payments.size]
                val days = latest + (oldest - latest) * (visits - 1 - visit) / (visits - 1)
                fun add(debit: Boolean, at: Long) {
                    entries += LedgerEntry(id("entry/$i/$visit/$debit"), client.id,
                        if (debit) EntryType.DEBT else EntryType.PAYMENT,
                        (if (debit) purchase else paid) * 1000L,
                        details = if (debit) debt else payment, createdAt = at,
                        repaymentDays = if (debit && finalVisit && i % 3 != 1) listOf(7, 14, 21, 28)[i % 4] else null)
                }
                val last = if (days == 0) {
                    val start = minOf(now, midnight + 9 * 3600000L)
                    val from = if (start < now) start else midnight
                    from + (now - from) * (8 - i) / 9
                } else time(days)
                // Move a small payment before the last purchase for alternating
                // customers, but only when their existing balance covers it.
                val paymentFirst = reverse && balances[i] - net > paid
                add(!paymentFirst, time(days + random.nextInt(3, 10)))
                add(paymentFirst, last)
            }
            client
        }
        check(customers.sumOf { customerBalance(it, entries) } == 5_250_000L)
        return customers to entries
    }
}
