package io.eddiegulay.tempo.i18n

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The languages Tempo speaks.
 *
 * Two, and the store knows it (`.planning/i18n/DECISIONS.md` §L1). The database's `name_ja`/`name_en`
 * column pair, the bundled fonts' Latin coverage and one/other pluralisation all assume exactly this
 * pair; a third language is a schema migration and a third [Strings] implementation, and pretending
 * otherwise would have bought generality nobody has asked for.
 *
 * [tag] is what goes in DataStore. It is a BCP-47 primary subtag rather than an ordinal because an
 * ordinal silently changes meaning the day someone reorders the enum, and this value is on disk.
 */
enum class Lang(val tag: String) {
    Ja("ja"),
    En("en"),
    ;

    companion object {
        /** Round-trips [tag]. Unknown or absent input is the caller's problem to default — see §L5. */
        fun fromTag(raw: String?): Lang? = entries.firstOrNull { it.tag == raw }
    }
}

/**
 * Every user-visible string in Tempo, in one place, resolved by language.
 *
 * **Why an interface and not `res/values-en/strings.xml`** (§L2). The domain layer has no `Context`:
 * 138 user-visible strings live in `gym/` — `RecordCopy`, `EngineRows`, `ChartGeometry` — and 21 more
 * in `data/`, all pure Kotlin covered by plain JUnit tests. Reading a string resource needs a
 * `Context`, and reading one in a unit test needs Robolectric, which `CONTRIBUTING.md` forbids.
 * Resources would push `Context` into the domain layer and take the copy tests off the JVM.
 *
 * The property that buys: **a missing translation does not compile.** An unimplemented interface
 * member is a build error. Android resources fall back to the default language silently, which in
 * this app means shipping Japanese to an English user — the exact failure this migration exists to
 * prevent, arriving quietly.
 *
 * Grouped into one nested interface per namespace so 787 strings stay navigable and two people can
 * migrate different pages without touching the same file.
 *
 * Composables read this from [LocalStrings]. **Domain code takes it as a parameter** — it is a plain
 * object with no Compose dependency, and that is what keeps the copy tests on the JVM.
 */
interface Strings {

    /** Which language this table is. Callers branch on it only for genuine behaviour splits (§L7). */
    val lang: Lang

    /** Numbers, dates and counters. Behaviour, not copy — see [Formats]. */
    val fmt: Formats

    val app: AppStrings
    val onboarding: OnboardingStrings
    val search: SearchStrings
    val searchAreas: SearchAreasStrings
    val dialog: DialogStrings
    val gym: GymStrings
    val home: HomeStrings
    val filter: FilterStrings
    val focus: FocusStrings
    val calendar: CalendarStrings
    val notifications: NotificationsStrings
    val block: BlockStrings
    val fault: FaultStrings
    val gymShared: GymSharedStrings
    val gymHome: GymHomeStrings
    val gymLibrary: GymLibraryStrings
    val gymExercise: GymExerciseStrings
    val gymBuilder: GymBuilderStrings
    val gymSettings: GymSettingsStrings
    val gymSession: GymSessionStrings
    val gymRecords: GymRecordsStrings
    val gymCue: GymCueStrings
    val catalog: CatalogStrings
}

/** App-wide chrome: the dock, and the names of the two modes. */
interface AppStrings {
    /**
     * The dock's four buttons, every one of them icon-only.
     *
     * These are `contentDescription`s, not labels — nothing is drawn. That makes them *more*
     * load-bearing rather than less: they are the sole naming of their control, so a dock left in
     * Japanese under an English UI is unusable with TalkBack rather than merely untranslated.
     */
    val dockHome: String
    val dockSearch: String
    val dockNotifications: String
    val dockGym: String

    /** The long-press that claims the default-home role. It has no visual affordance at all. */
    val dockSetDefault: String

    /** Long-press on the Search dock icon. */
    val dockSearchAreas: String
}

/** The first-launch permission walkthrough. */
interface OnboardingStrings {
    val welcome: String
    val preamble: String

    val defaultHomeTitle: String
    val defaultHomeRationale: String

    val notificationAccessTitle: String
    val notificationAccessRationale: String

    val grant: String
    val later: String
    val granted: String

    /** The settled state after deferring — distinct from [later], which is still an action. */
    val laterSet: String
    val begin: String

    /** The language row, which sits above 「ようこそ」 and shows exactly once (§L6). */
    val languageLabel: String
}

/** Search, which doubles as the app drawer and hosts the app's global settings. */
interface SearchStrings {
    val heading: String
    val placeholder: String
    val empty: String

    /**
     * Shown while the app inventory is still loading — distinct from [empty], which means the search
     * found nothing. Loading is not empty; conflating them is the mistake this codebase has caught
     * five times in the gym feature alone.
     *
     * It is punctuation rather than a word, and still belongs here: 「・・・」 is three CJK middle dots,
     * which Latin typography does not spell that way.
     */
    val loading: String

    val hiddenApps: String
    val more: String
    val appearance: String
    val light: String
    val dark: String
    val close: String
    val styleWashi: String
    val styleGlass: String
    val language: String

    /** Row actions: the tap target and the long-press menu, both announced only to TalkBack. */
    val launch: String
    val menu: String

    /** The per-app long-press menu. */
    val appInfo: String
    val hideApp: String
    val uninstall: String

    /**
     * Prefix on a row's last-updated date, e.g. 更新 6月10日 / Updated 10 Jun.
     *
     * A prefix rather than a formatted sentence because the date beside it comes from a different
     * layer; the two are joined at the call site. The date format itself is a `fmt.*` concern and is
     * still the one hard-coded `DateTimeFormatter` in the app.
     */
    val updatedPrefix: String

    /** Section label above people-context hand-offs (Call, Contacts, WhatsApp, Google). */
    val handOffSection: String
    val handOffCall: String
    val handOffWhatsApp: String
    val handOffWhatsAppNumberSubtitle: String
    val handOffFindContacts: String
    val handOffSearchContacts: String
    val handOffSearchWhatsApp: String
    val handOffSearchGoogle: String
    val handOffComposeEmail: String
    val handOffSearchMail: String
    val handOffSearchMaps: String
    val handOffCalendarSection: String
    val peopleSection: String
    val spotifySection: String
    val spotifyOpen: String
    val contactMessage: String
    val contactsAllow: String
    val contactsAllowHint: String

    val categoryGame: String
    val categoryAudio: String
    val categoryVideo: String
    val categoryImage: String
    val categorySocial: String
    val categoryNews: String
    val categoryMaps: String
    val categoryProductivity: String
    val categoryAccessibility: String
}

/** Long-press Search: which sources Search may use. */
interface SearchAreasStrings {
    val kana: String?
    val title: String
    val subtitle: String
    val toggleOn: String
    val toggleOff: String
    val calendarNeedsAccess: String
    val contactsNeedsAccess: String
    val apps: String
    val phone: String
    val contacts: String
    val whatsApp: String
    val google: String
    val email: String
    val calendar: String
    val spotify: String
    val maps: String
}

/** Modal dialogs. */
interface DialogStrings {
    val modeFocusTitle: String
    val modeFocusSubtitle: String
    val modeGymTitle: String
    val modeGymSubtitle: String
    val dismiss: String

    /**
     * The three calendar-write confirmations: heading, button, and the consequence.
     *
     * Grouped as a triple per operation rather than as nine flat keys, because the three lines of one
     * dialog have to agree with each other and a mismatched set is invisible in review — a heading
     * that asks about deleting over a button that says "add" compiles perfectly.
     *
     * **The consequence line is the point of the dialog.** The user knows they pressed save; what they
     * may not have in mind is that a calendar is not private state — this reaches every device they
     * own and, for an event with guests, other people's inboxes, and a deletion cannot be withdrawn.
     * Translate the *consequence*, never soften it.
     */
    val eventCreate: WriteConfirmStrings
    val eventUpdate: WriteConfirmStrings
    val eventDelete: WriteConfirmStrings

    /**
     * The language picker's own copy.
     *
     * Deliberately thin: the two rows name themselves in their own language and are *not* translated
     * (§L6). A row reading "Japanese" under an English UI is useless to the person who needs it.
     */
    val languageTitle: String
}

/** One calendar-write confirmation: what it asks, what the button says, and what will happen. */
interface WriteConfirmStrings {
    val heading: String
    val confirm: String
    val consequence: String
}

/**
 * 鍛錬. Opened here with its first three strings; the rest of the feature's 546 arrive with the page
 * migrations.
 *
 * The tier words are first because they are load-bearing elsewhere: `Tier` used to carry them as
 * constructor arguments *and* store them in the database (§L3). The enum keeps storing 入門 as an
 * opaque token so the schema's CHECK constraint and every existing row still work; only the display
 * word moved here.
 */
interface GymStrings {
    val tierBeginner: String
    val tierIntermediate: String
    val tierAdvanced: String
}

/**
 * The active table.
 *
 * `staticCompositionLocalOf`, exactly like `LocalTempoColors` and for the same reason: it does not
 * track reads, so changing it recomposes the provider's whole content lambda. That is what makes a
 * language switch instant and total rather than a slow wave of individually-invalidated `Text`s.
 *
 * Defaulting to [StringsJa] rather than throwing keeps previews and any composable rendered outside
 * `TempoApp` working, and matches what the app shipped before it spoke two languages.
 */
val LocalStrings = staticCompositionLocalOf<Strings> { StringsJa }

/** Resolve a table without Compose — for domain code, services and tests. */
fun stringsFor(lang: Lang): Strings = when (lang) {
    Lang.Ja -> StringsJa
    Lang.En -> StringsEn
}
