package com.moodtrack.app.debug

import com.moodtrack.app.data.MoodDao
import com.moodtrack.app.data.MoodEntry
import com.moodtrack.app.data.PreferencesManager
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Debug-only seeder used for AI Studio Preview testing.
 * Compiled ONLY in the debug build type; release builds use the empty no-op stub.
 */
object PreviewSampleSeeder {

    private data class SeedSpec(
        val id: Long,
        val daysAgo: Long,
        val hour: Int,
        val minute: Int,
        val score: Int,
        val place: String,
        val people: String,
        val activity: String,
        val note: String
    )

    private val specs = listOf(
        SeedSpec(1797762600000L, 0, 9, 30, 8, "Maison", "Partenaire", "Repas", "[Test file] Petit déjeuner tranquille du dimanche avec café chaud et croissants."),
        SeedSpec(1797710400000L, 1, 19, 0, 9, "Café / Resto", "Amis", "Repas", "[Test file] Super dîner de retrouvailles, beaucoup de rires."),
        SeedSpec(1797674400000L, 1, 9, 0, 7, "Extérieur", "Seul(e)", "Sport", "[Test file] Sortie running matinale dans le froid, plein d'énergie ensuite."),
        SeedSpec(1797622200000L, 2, 18, 30, 8, "Maison", "Partenaire", "Loisirs", "[Test file] Soirée film et plaid pour fêter le week-end."),
        SeedSpec(1797595200000L, 2, 11, 0, 6, "Travail", "Collègues", "Travail", "[Test file] Dernière réunion de sprint un peu longue mais productive."),
        SeedSpec(1797537600000L, 3, 19, 0, 5, "Maison", "Seul(e)", "Tâches", "[Test file] Ménage et courses de fin de semaine, un peu fatigué."),
        SeedSpec(1797505200000L, 3, 10, 0, 7, "Travail", "Collègues", "Travail", "[Test file] Bonne avance sur le dossier principal."),
        SeedSpec(1797454800000L, 4, 20, 0, 4, "Maison", "Seul(e)", "Repos", "[Test file] Journée dense et stressante, besoin de calme ce soir."),
        SeedSpec(1797417000000L, 4, 9, 30, 3, "Transports", "Seul(e)", "Divers/Autres", "[Test file] Gros retard de train sous la pluie, moral en baisse."),
        SeedSpec(1797364800000L, 5, 19, 0, 8, "Extérieur", "Amis", "Sport", "[Test file] Séance de badminton super intense et défoulante."),
        SeedSpec(1797331200000L, 5, 9, 40, 6, "Travail", "Collègues", "Travail", "[Test file] Matinée calme pour rattraper mes e-mails."),
        SeedSpec(1797282000000L, 6, 20, 0, 7, "Maison", "Famille", "Repas", "[Test file] Appel vidéo avec la famille pendant le dîner."),
        SeedSpec(1797244800000L, 6, 9, 40, 5, "Travail", "Seul(e)", "Travail", "[Test file] Reprise du lundi un peu lente, mais bonne concentration."),
        SeedSpec(1797192000000L, 7, 19, 0, 9, "Maison", "Famille", "Loisirs", "[Test file] Après-midi jeux de société, excellente ambiance."),
        SeedSpec(1797159600000L, 7, 10, 0, 8, "Extérieur", "Partenaire", "Balade", "[Test file] Promenade ensoleillée au parc, ça fait un bien fou."),
        SeedSpec(1797109200000L, 8, 20, 0, 10, "Café / Resto", "Amis", "Loisirs", "[Test file] Anniversaire surprise réussi, soirée mémorable !"),
        SeedSpec(1797069600000L, 8, 9, 0, 7, "Maison", "Seul(e)", "Tâches", "[Test file] Rangement de l'appartement terminé rapidement."),
        SeedSpec(1797019200000L, 9, 19, 0, 8, "Maison", "Partenaire", "Repas", "[Test file] Cuisine maison improvisée, vraiment délicieuse."),
        SeedSpec(1796983200000L, 9, 9, 0, 6, "Travail", "Collègues", "Travail", "[Test file] Présentation client terminée sans accroc."),
        SeedSpec(1796932800000L, 10, 19, 0, 5, "Maison", "Seul(e)", "Repos", "[Test file] Un peu de fatigue en milieu de semaine, lecture légère."),
        SeedSpec(1796898600000L, 10, 9, 30, 7, "Café / Resto", "Collègues", "Repas", "[Test file] Pause café sympa avant d'attaquer la journée."),
        SeedSpec(1796846400000L, 11, 19, 0, 2, "Maison", "Seul(e)", "Repos", "[Test file] Grosse migraine toute l'après-midi, couché tôt."),
        SeedSpec(1796810400000L, 11, 9, 0, 4, "Travail", "Collègues", "Travail", "[Test file] Beaucoup d'imprévus et de pression aujourd'hui."),
        SeedSpec(1796760000000L, 12, 19, 0, 7, "Extérieur", "Seul(e)", "Sport", "[Test file] Bonne séance de musculation pour relâcher la tension."),
        SeedSpec(1796725800000L, 12, 9, 30, 6, "Maison", "Seul(e)", "Travail", "[Test file] Télétravail efficace, ambiance calme."),
        SeedSpec(1796673600000L, 13, 19, 0, 8, "Maison", "Partenaire", "Loisirs", "[Test file] Nouvelle série commencée, très bon moment."),
        SeedSpec(1796641200000L, 13, 10, 0, 5, "Transports", "Seul(e)", "Divers/Autres", "[Test file] Trajet un peu long mais podcast intéressant."),
        SeedSpec(1796589000000L, 14, 19, 30, 9, "Maison", "Famille", "Repas", "[Test file] Dimanche midi prolongé en famille, très ressourçant."),
        SeedSpec(1796554800000L, 14, 10, 0, 8, "Extérieur", "Amis", "Balade", "[Test file] Marché de Noël et vin chaud, super matinée."),
        SeedSpec(1796500800000L, 15, 19, 0, 7, "Café / Resto", "Partenaire", "Repas", "[Test file] Petit resto italien très agréable."),
        SeedSpec(1796414400000L, 16, 19, 0, 6, "Maison", "Seul(e)", "Loisirs", "[Test file] Session de jeu vidéo pour décompresser."),
        SeedSpec(1796378400000L, 16, 9, 0, 7, "Travail", "Collègues", "Travail", "[Test file] Objectifs de la semaine validés."),
        SeedSpec(1796328000000L, 17, 19, 0, 5, "Maison", "Seul(e)", "Tâches", "[Test file] Paperasse administrative enfin réglée."),
        SeedSpec(1796245200000L, 18, 20, 0, 4, "Extérieur", "Seul(e)", "Balade", "[Test file] Temps gris et froid, petite baisse d'entrain."),
        SeedSpec(1796158800000L, 19, 20, 0, 8, "Extérieur", "Amis", "Sport", "[Test file] Course en groupe malgré la fraîcheur."),
        SeedSpec(1796072400000L, 20, 20, 0, 6, "Maison", "Seul(e)", "Repos", "[Test file] Soirée calme, préparation de la semaine."),
        SeedSpec(1795986000000L, 21, 20, 0, 9, "Maison", "Partenaire", "Loisirs", "[Test file] Lecture au coin du feu toute l'après-midi."),
        SeedSpec(1795899600000L, 22, 20, 0, 7, "Café / Resto", "Amis", "Loisirs", "[Test file] Ciné puis verre en ville, chouette soirée."),
        SeedSpec(1795813200000L, 23, 20, 0, 3, "Travail", "Collègues", "Travail", "[Test file] Journée épuisante avec un problème technique bloquant."),
        SeedSpec(1795726800000L, 24, 20, 0, 6, "Maison", "Famille", "Repas", "[Test file] Bonne soupe maison qui réchauffe."),
        SeedSpec(1795640400000L, 25, 20, 0, 7, "Extérieur", "Seul(e)", "Balade", "[Test file] Grande marche après le travail pour s'aérer."),
        SeedSpec(1795554000000L, 26, 20, 0, 1, "Maison", "Seul(e)", "Repos", "[Test file] Très mauvaise nuit, grosse baisse de moral et fatigue."),
        SeedSpec(1795467600000L, 27, 20, 0, 5, "Travail", "Seul(e)", "Travail", "[Test file] Début de semaine standard, rien à signaler."),
        SeedSpec(1795381200000L, 28, 20, 0, 8, "Maison", "Famille", "Loisirs", "[Test file] Brunch dominical réussi avec toute la famille."),
        SeedSpec(1795294800000L, 29, 20, 0, 9, "Extérieur", "Partenaire", "Balade", "[Test file] Randonnée automnale magnifique sous le soleil."),
        SeedSpec(1795208400000L, 30, 20, 0, 7, "Café / Resto", "Collègues", "Repas", "[Test file] Afterwork détendu après un gros projet."),
        SeedSpec(1795122000000L, 31, 20, 0, 6, "Maison", "Seul(e)", "Sport", "[Test file] Séance de yoga et étirements à la maison."),
        SeedSpec(1795035600000L, 32, 20, 0, 4, "Transports", "Seul(e)", "Divers/Autres", "[Test file] Bouchons interminables au retour du bureau."),
        SeedSpec(1794949200000L, 33, 20, 0, 8, "Travail", "Collègues", "Travail", "[Test file] Super retour de l'équipe sur mon idée."),
        SeedSpec(1794862800000L, 34, 20, 0, 10, "Maison", "Partenaire", "Loisirs", "[Test file] Excellente nouvelle reçue aujourd'hui, journée parfaite !")
    )

    fun applyDebugPreferences(prefs: PreferencesManager) {
        prefs.languageMode = PreferencesManager.LANG_FR
        prefs.themeMode = PreferencesManager.THEME_DARK
    }

    suspend fun seedIfNeeded(dao: MoodDao, prefs: PreferencesManager) {
        val count = dao.getTotalEntriesCount()
        if (prefs.hasSeededPreviewSampleV4 && count > 0) return

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val entries = specs.map { spec ->
            val instant = today.minusDays(spec.daysAgo)
                .atTime(LocalTime.of(spec.hour, spec.minute))
                .atZone(zone)
                .toInstant()
            MoodEntry(
                id = spec.id,
                date = instant.toString(),
                score = spec.score,
                place = spec.place,
                people = spec.people,
                activity = spec.activity,
                note = spec.note
            )
        }
        dao.insertAll(entries)
        prefs.markDataModified()
        prefs.hasSeededPreviewSampleV4 = true
    }
}
