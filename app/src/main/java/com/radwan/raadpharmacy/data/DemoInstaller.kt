package com.radwan.raadpharmacy.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.radwan.raadpharmacy.cloud.EntryActorStore
import com.radwan.raadpharmacy.customer.CustomerPhotoStore
import com.radwan.raadpharmacy.shopping.MedicineShoppingStore
import com.radwan.raadpharmacy.shopping.ShoppingItem
import com.radwan.raadpharmacy.shopping.ShoppingSnapshot
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object DemoInstaller {
    private val mutex = Mutex()
    suspend fun prepare(context: Context) = mutex.withLock {
        val prefs = context.getSharedPreferences("demo", Context.MODE_PRIVATE)
        if (prefs.getBoolean("installed", false)) return@withLock
        val (customers, entries) = DemoLedger.create()
        val dao = PharmacyLedgerDatabase.get(context).dao()
        dao.seedDemoIfEmpty(customers.map(Customer::toEntity), entries.map(LedgerEntry::toEntity))
        val actors = EntryActorStore.get(context)
        actors.rememberProfiles(DemoLedger.team)
        CustomerCreatorNameStore.save(context, DemoLedger.team.first().displayName)
        entries.forEachIndexed { i, entry ->
            actors.rememberActor(entry.id, DemoLedger.team[(i * 7 + i / 5) % 3].id)
        }
        val sheet = context.assets.open("portraits.jpg").use { checkNotNull(BitmapFactory.decodeStream(it)) }
        try {
            val photos = CustomerPhotoStore(context)
            val width = sheet.width / 5
            val height = sheet.height / 6
            customers.forEachIndexed { i, customer ->
                val tile = Bitmap.createBitmap(sheet, i % 5 * width + 3, i / 5 * height + 3, width - 6, height - 6)
                try {
                    val data = ByteArrayOutputStream()
                    check(tile.compress(Bitmap.CompressFormat.JPEG, 94, data))
                    photos.saveDemo(customer.id, data.toByteArray())
                } finally { tile.recycle() }
            }
        } finally { sheet.recycle() }
        val shopping = MedicineShoppingStore.get(context)
        val owner = checkNotNull(shopping.identity())
        val items = listOf("شرائط قياس السكر" to "٦ علب", "جهاز قياس الضغط" to "قطعتان",
            "شاش معقم" to "قياس ١٠ × ١٠", "ميزان حرارة رقمي" to "٤ قطع",
            "قفازات طبية" to "قياس وسط", "قطن طبي" to "١٢ عبوة", "لاصق طبي" to "ثلاثة أحجام")
        shopping.local.merge(owner, ShoppingSnapshot(owner.owner, owner.pharmacy, items.mapIndexed { i, item ->
            ShoppingItem(DemoLedger.id("item/$i"), item.first, item.second,
                createdAt = System.currentTimeMillis() - (i + 1) * 4500000L,
                createdBy = DemoLedger.team[i % 3].displayName)
        }, areas = customers.map { it.area }.distinct()))
        check(prefs.edit().putBoolean("installed", true).commit())
    }
}
