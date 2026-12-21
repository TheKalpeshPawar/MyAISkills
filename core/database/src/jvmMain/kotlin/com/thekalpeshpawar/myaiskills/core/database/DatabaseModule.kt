package com.thekalpeshpawar.myaiskills.core.database

import androidx.room.Room
import com.thekalpeshpawar.myaiskills.core.model.dataFolder
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the database that is stored in the user's data folder. */
val databaseModule: Module = module {
    single {
        val folder = dataFolder(
            style = get(),
            home = System.getProperty("user.home"),
            environment = System::getenv,
        )
        folder.mkdirs()
        databaseBuilder(File(folder, "myaiskills.db")).open(Dispatchers.IO)
    }
    single { get<AppDatabase>().sourceDao() }
    single { get<AppDatabase>().itemDao() }
    single { get<AppDatabase>().summaryDao() }
    single { get<AppDatabase>().settingDao() }
}

internal fun databaseBuilder(file: File) = Room.databaseBuilder<AppDatabase>(file.absolutePath)
