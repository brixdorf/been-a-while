// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Opens a database made by an older version of the app, from the schemas kept in git. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun from1_keepsEveryPersonAndReachOut() = runBlocking<Unit> {
        val schema = File("schemas/${BeenAWhileDatabase::class.java.name}/1.json").readText()
        val old = Json.parseToJsonElement(schema).jsonObject.getValue("database").jsonObject
        context.openOrCreateDatabase("old.db", 0, null).use { db ->
            old.getValue("entities").jsonArray.map { it.jsonObject }.forEach { table ->
                val name = table.getValue("tableName").jsonPrimitive.content
                val indices = table["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(table) + indices).forEach {
                    val sql = it.getValue("createSql").jsonPrimitive.content
                    db.execSQL(sql.replace("\${TABLE_NAME}", name))
                }
            }
            old.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            db.execSQL("INSERT INTO person VALUES (1, 'Mom', '111', 'key-1', 10, NULL)")
            db.execSQL("INSERT INTO person VALUES (2, NULL, '222', 'key-2', 20, 30)")
            db.execSQL("INSERT INTO reach_out VALUES (5, 2, 25, 'WHATSAPP')")
            db.version = 1
        }

        val database = Room.databaseBuilder(context, BeenAWhileDatabase::class.java, "old.db")
            .setDriver(AndroidSQLiteDriver()).build()

        assertEquals(
            listOf(
                PersonEntity(1, "Mom", "111", "key-1", 10),
                PersonEntity(2, null, "222", "key-2", 20, removedAt = 30)
            ),
            database.personDao().everyone()
        )
        assertEquals(
            listOf(ReachOutEntity(5, 2, 25, ReachOutMethod.WHATSAPP)),
            database.personDao().observeReachOuts().first()
        )
        database.close()
    }
}
