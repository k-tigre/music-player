import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id(Plugin.Id.KotlinJvm.value)
    id(Plugin.Id.ComposeMultiplatform.value)
    id(Plugin.Id.KotlinCompose.value)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(compose.ui)
    implementation(compose.components.resources)

    implementation(Library.KotlinStd.notation)
    implementation(Library.CoroutinesCore.notation)
    implementation(Library.CoroutinesSwing.notation)
    implementation(Library.Jnativehook)
    implementation(Library.Decompose.notation)
    implementation(Library.DecomposeExtensions.notation)
    implementation(Library.CoilCompose.notation)
    implementation("net.java.dev.jna:jna:5.14.0")
    implementation("net.java.dev.jna:jna-platform:5.14.0")
    implementation("com.github.hypfvieh:dbus-java-core:4.3.2")
    implementation("com.github.hypfvieh:dbus-java-transport-native-unixsocket:4.3.2")

    implementation(project(Project.Tools.Entity.name))
    implementation(project(Project.Tools.Coroutines.name))
    implementation(project(Project.Tools.Analytics.name))
    implementation(project(Project.Tools.Analytics.Music.name))
    implementation(project(Project.Tools.Presentation.Compose.name))
    implementation(project(Project.Tools.Presentation.Decompose.name))
    implementation(TigreLogger.Artifact.Core)
    implementation(TigreLogger.Artifact.Console)

    implementation(project(Project.Core.Music.Entity.Catalog.name))
    implementation(project(Project.Core.Music.Entity.Playback.name))
    implementation(project(Project.Core.Music.Data.Catalog.name))
    implementation(project(Project.Core.Music.Data.Playback.name))
    implementation(project(Project.Core.Music.Entity.Playlist.name))
    implementation(project(Project.Core.Data.Storage.Preferences.name))
    implementation(project(Project.Core.Music.Data.Storage.Database.name))

    implementation(project(Project.Core.Base.Presentation.Player.name))
    implementation(project(Project.Core.Music.Presentation.Catalog.name))
    implementation(project(Project.Core.Music.Presentation.PlaylistCurrentQueue.name))
    implementation(project(Project.Core.Music.Presentation.PlaylistLibrary.name))
    implementation(project(Project.Core.Music.Presentation.Favorites.name))
    implementation(project(Project.Core.Music.Data.Playlist.name))
    implementation(project(Project.Core.Music.Data.Favorites.name))
}

compose {
    resources {
        publicResClass = true
        packageOfResClass = "by.tigre.music.player.desktop.resources"
    }
}

// Reuse Android MusicPlayer version; BUILD += minute-of-week for MSI reinstalls.
// See process/kmp/desktop-windows-shortcuts.md
val desktopPackageVersion = Application.MusicPlayer.version.desktopPackageVersion()

compose.desktop {
    application {
        mainClass = "by.tigre.music.player.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "MusicPlayer"
            packageVersion = desktopPackageVersion
            modules("java.sql")
            appResourcesRootDir.set(project.layout.projectDirectory.dir("packaging"))

            macOS {
                bundleID = Application.MusicPlayer.id
                dockName = "Music Player"
                iconFile.set(project.file("icons/app.icns"))
                // No Apple Developer ID. Apple Silicon still needs a signature;
                // adhocSignMacApp applies `codesign -s -` after packaging.
                signing {
                    sign.set(false)
                }
            }
            windows {
                iconFile.set(project.file("icons/app.ico"))
                menu = true
                menuGroup = "Music Player"
                shortcut = true
            }
            linux {
                iconFile.set(project.file("icons/app.png"))
            }
        }
    }
}

val macAppDir = layout.buildDirectory.dir("compose/binaries/main/app")
val macAppDisplayName = "MusicPlayer"

tasks.register("adhocSignMacApp") {
    group = "compose desktop"
    description = "Ad-hoc sign MusicPlayer.app so it launches without a Developer ID"
    dependsOn("createDistributable")
    onlyIf { System.getProperty("os.name").orEmpty().contains("Mac", ignoreCase = true) }
    doLast {
        val app = macAppDir.get().asFile.resolve("$macAppDisplayName.app")
        check(app.resolve("Contents/MacOS").isDirectory) { "$macAppDisplayName.app not found at $app" }
        fun run(vararg args: String) {
            val result = ProcessBuilder(*args).inheritIO().start().waitFor()
            check(result == 0) { "Command failed ($result): ${args.joinToString(" ")}" }
        }
        run("codesign", "--force", "--deep", "--sign", "-", app.absolutePath)
        run("xattr", "-cr", app.absolutePath)
        val zip = app.parentFile.resolve("MusicPlayer-unsigned.zip")
        run("ditto", "-c", "-k", "--keepParent", app.absolutePath, zip.absolutePath)
        logger.lifecycle("Ad-hoc signed: $app")
        logger.lifecycle("Zip: $zip")
        logger.lifecycle("Install: cp -R \"$app\" /Applications/")
    }
}
