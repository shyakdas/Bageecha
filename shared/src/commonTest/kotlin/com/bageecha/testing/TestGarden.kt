package com.bageecha.testing

import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.toFields
import com.bageecha.feature.garden.data.BedDocument
import com.bageecha.feature.garden.data.FirestoreGardenRepository
import com.bageecha.feature.garden.data.PlantDocument
import com.bageecha.feature.garden.domain.model.PlantKind
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days

/** The real Firestore garden code on an in-memory store, at [FixedClock]'s time in UTC. */
fun testGarden(store: InMemoryDocumentStore, auth: TestAuthRepository) =
    FirestoreGardenRepository(store, auth, FixedClock, TimeZone.UTC)

/** Writes a bed straight into the store. */
fun InMemoryDocumentStore.seedBed(id: String, name: String, uid: String = TestAuthRepository.Asha.uid) =
    merge(OwnerPaths.bed(uid, id), BedDocument(name = name, kind = PlantKind.Money.name).toFields())

/**
 * Writes a plant straight into the store. [wateredDaysAgo] null means never watered; the plant was
 * added [addedDaysAgo] days ago.
 */
@Suppress("LongParameterList") // A test seed names every field it cares about.
fun InMemoryDocumentStore.seedPlant(
    id: String,
    name: String,
    bedId: String,
    waterEveryDays: Int = 2,
    wateredDaysAgo: Int? = null,
    addedDaysAgo: Int = 30,
    feedEveryDays: Int? = null,
    issue: String? = null,
    uid: String = TestAuthRepository.Asha.uid,
) {
    val now = FixedClock.now()
    merge(
        OwnerPaths.plant(uid, id),
        PlantDocument(
            name = name,
            bedId = bedId,
            waterEveryDays = waterEveryDays,
            feedEveryDays = feedEveryDays,
            addedAt = (now - addedDaysAgo.days).toEpochMilliseconds(),
            lastWateredAt = wateredDaysAgo?.let { (now - it.days).toEpochMilliseconds() },
            lastFedAt = (now - addedDaysAgo.days).toEpochMilliseconds(),
            issue = issue,
        ).toFields(),
    )
}

/** A small garden: two beds, three plants, two of them due for water today and one with an issue. */
fun InMemoryDocumentStore.seedSmallGarden() {
    seedBed("terrace", "Terrace pots")
    seedBed("front", "Front garden")
    seedPlant("money", "Money plant", "terrace", waterEveryDays = 2, wateredDaysAgo = 3)
    seedPlant("tulsi", "Tulsi", "terrace", waterEveryDays = 1, wateredDaysAgo = 1)
    seedPlant("rose", "Desi rose", "front", waterEveryDays = 3, wateredDaysAgo = 1, issue = "Black spots")
}
