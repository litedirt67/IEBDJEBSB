package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerAccountEntity::class,
        WeaponSkinEntity::class,
        AuctionListingEntity::class,
        TradeOfferEntity::class,
        FriendEntity::class,
        ChatMessageEntity::class,
        CustomModelEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FleeFortDatabase : RoomDatabase() {
    abstract fun fleeFortDao(): FleeFortDao

    companion object {
        @Volatile
        private var INSTANCE: FleeFortDatabase? = null

        fun getInstance(context: Context): FleeFortDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FleeFortDatabase::class.java,
                    "flee_fort_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
