package app.legenda.feature.home.logic

import app.legenda.core.data.Birthday
import app.legenda.core.data.BirthdayCheck
import java.time.LocalDate

/** Lines and rules for the name and birthday the learner gives. Both are optional. */
object PersonalCopy {
    const val NOT_YET = "That day has not come yet."
    const val PARTIAL = "Add the day, month and full year."
    const val NOT_REAL = "That date does not exist."

    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    /** For example "29 December. You are 28.", with "Happy birthday." added on the day itself. */
    fun birthdayLine(birthday: LocalDate, today: LocalDate): String {
        val line = "${birthday.dayOfMonth} ${MONTHS[birthday.monthValue - 1]}. You are ${Birthday.age(birthday, today)}."
        return if (Birthday.isToday(birthday, today)) "$line Happy birthday." else line
    }

    /** The first line of the cover step once a name is known. */
    fun coverLine(name: String): String =
        "Good to meet you, $name. Now choose the cover you will answer to. Shuffle until one fits."

    fun knownAs(name: String): String = "Known to Voron as $name."

    /** Only a complete date that is impossible or in the future blocks the next step. */
    fun blocksContinue(check: BirthdayCheck): Boolean =
        check == BirthdayCheck.Partial || check == BirthdayCheck.Impossible || check == BirthdayCheck.Future

    fun problem(check: BirthdayCheck): String? = when (check) {
        BirthdayCheck.Future -> NOT_YET
        BirthdayCheck.Impossible -> NOT_REAL
        else -> null
    }
}
