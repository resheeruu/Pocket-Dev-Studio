package com.pocketdevstudio.app

import android.app.Application
import com.pocketdevstudio.app.data.AppDatabase
import com.pocketdevstudio.app.data.ProjectRepository

class PocketApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val projectRepository: ProjectRepository by lazy { ProjectRepository(database.projectDao()) }
}
