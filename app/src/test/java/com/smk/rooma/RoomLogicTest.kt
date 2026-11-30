package com.smk.rooma

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.smk.rooma.data.Repo
import com.smk.rooma.util.Formats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomLogicTest {

    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        runBlocking { Repo.ensureSeeded(ctx) }
    }

    @Test
    fun seedMembuatAkunSekolah() = runBlocking {
        val admin = Repo.login(ctx, "admin@admin.smktelkom-pwt.sch.id", "Admin7510")
        assertNotNull("admin harus bisa login", admin)
        assertEquals("admin", admin!!.role)

        val guru = Repo.login(ctx, "ibu.peri@smktelkom-pwt.sch.id", "Nadia0mdpl")
        assertNotNull("wali kelas harus bisa login", guru)
        assertEquals("teacher", guru!!.role)

        val siswa = Repo.login(ctx, "47@student.smktelkom-pwt.sch.id", "hihuuu123")
        assertNotNull("siswa harus bisa login", siswa)
        assertEquals("student", siswa!!.role)

        assertEquals(null, Repo.login(ctx, "admin@admin.smktelkom-pwt.sch.id", "salah"))
    }

    @Test
    fun bookingTanggalLampauDitolak() = runBlocking {
        val guru = Repo.login(ctx, "ibu.peri@smktelkom-pwt.sch.id", "Nadia0mdpl")!!
        val room = Repo.db(ctx).roomDao().get(1)
        assertNotNull(room)

        val hasil = Repo.createBooking(
            ctx, room!!.id, guru.id, "2020-01-01", "10:00", "12:00",
            "Uji tanggal lampau", "", 10
        )
        assertTrue("tanggal lampau harus ditolak", !hasil.ok)
        assertTrue(hasil.message.contains("masa lalu", ignoreCase = true))
    }

    @Test
    fun bookingJauhKeDepanDiterimaDanCatatanTersimpan() = runBlocking {
        val guru = Repo.login(ctx, "ibu.peri@smktelkom-pwt.sch.id", "Nadia0mdpl")!!
        val room = Repo.db(ctx).roomDao().get(1)!!

        val jauh = Formats.today().plusDays(30).toString()
        val hasil = Repo.createBooking(
            ctx, room.id, guru.id, jauh, "10:00", "12:00",
            "Rapat evaluasi semester", "Butuh proyektor", 20
        )
        assertTrue("booking 30 hari ke depan harus diterima: ${hasil.message}", hasil.ok)

        val tersimpan = Repo.db(ctx).bookingDao().observeByUser(guru.id)
            .first()
            .firstOrNull { it.booking.date == jauh }

        assertNotNull("booking harus tersimpan di database", tersimpan)
        assertEquals("Butuh proyektor", tersimpan!!.booking.notes)
    }

    @Test
    fun tanggalBerbedaTidakBentrok() = runBlocking {
        val guru = Repo.login(ctx, "ibu.peri@smktelkom-pwt.sch.id", "Nadia0mdpl")!!
        val room = Repo.db(ctx).roomDao().get(1)!!

        val d1 = Formats.today().plusDays(40).toString()
        val d2 = Formats.today().plusDays(45).toString()

        val a = Repo.createBooking(ctx, room.id, guru.id, d1, "09:00", "11:00", "Uji tanggal A", "", 10)
        val b = Repo.createBooking(ctx, room.id, guru.id, d2, "09:00", "11:00", "Uji tanggal B", "", 10)
        assertTrue("tanggal pertama harus diterima", a.ok)
        assertTrue("tanggal lain, jam sama, harus tetap diterima: ${b.message}", b.ok)

        val bentrok = Repo.createBooking(ctx, room.id, guru.id, d1, "10:00", "12:00", "Uji bentrok", "", 10)
        assertTrue("jam beririsan di tanggal sama harus ditolak", !bentrok.ok)
    }
}
