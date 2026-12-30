# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the versions follow
[Semantic Versioning](https://semver.org/). The section of a version is used as the text of its
GitHub release, so every release needs an entry here before its tag is pushed.

## [Unreleased]

## [1.7.1] - 2026-12-30

### Fixed
- On Android 7, with the light theme, the navigation buttons could not be seen in the schedule, in "About" and in
  the privacy policy: they were white on white.
- With the phone in landscape and the camera cutout on one side, the buttons at the bottom of the form line up
  with its fields.
- With the phone in landscape and the keyboard open, the dialogs to write in (payment, extra payment, new rate,
  income, subscription, backup password) went under the status bar and the keyboard, or left no room to see what
  was being written. They now stay between the two, and scroll.
- The APRC of a loan without interest and fees was shown as "-0.00%": it is "0.00%".
- On Android 7 and 8, turning the phone while the list was open put the cursor in the search field by itself: the
  list scrolled to it and the keyboard opened.
- With a theme different from the one of the phone, now and then the system bars went back to the colors of the
  phone: the time and the icons could not be read, dark on dark.

## [1.7.0] - 2026-12-26

### Security
- A backup exported with a password could be written without it: it happened when the phone was rotated,
  or the app was closed by Android, while choosing where to save the file. The password is now kept, or
  asked again. **If you protected a backup with a password, export it again.**

### Added
- US dollar and Brazilian real among the currencies. An amount can also be pasted with its currency when that
  has letters, such as "R$ 1.234,50" or "CHF 100".

### Changed
- Leaving the form of a debt or credit asks first when something you entered would be lost.
- Turning on "Record installments automatically" for an existing entry, or moving its due dates into the
  past, says how many installments it marks as paid.
- The Bulgarian lev is no longer offered among the currencies: Bulgaria has used the euro since 2026.

### Fixed
- The copy to the Google account and the transfer to a new phone saved nothing: a flag was missing, and
  Android never asked the app for its files. With the setting on the data is now copied, and moving to
  a new phone brings it along whatever the setting (from Android 9). Turning the setting off replaces the
  saved copy with an empty one at the next backup of the phone.
- With more than 25 MB of documents Google refuses the whole copy of an app: the documents are now left
  out, so that debts, credits and payments are saved anyway. Opening a document that is not on the phone
  says so.
- Restoring an encrypted backup: the request for the password no longer opens with the "wrong password"
  error of an earlier attempt, shows that it is working, and "Cancel" stops a restore already started.
- Restoring a backup deleted every attached document without saying it. The ones of the debts and credits
  that are also in the file are now kept, and the confirmation says what happens to the others.
- Tapping a notification or the widget while the app was open put a second copy of it on top of the
  first, asking again to unlock and leaving two of them to close. The open app now comes back as it was.
- After a partial payment the notification, the widget, the upcoming due dates and the message sent to
  the borrower still asked for the whole installment: they now show what is left. If the installment
  gets lower than what was already paid (new rate, extra payment), it counts as settled.
- "Repay in full" also counted the installments already late, which then stayed to be paid all the same. An
  extra payment now covers only what is not due yet, and says so.
- An extra payment made after paying an installment ahead of its due date changed that installment too, and
  the outstanding balance did not go down by the amount paid. One already entered this way can be corrected
  by deleting it and entering it again.
- After repaying a loan in full its balance chart stopped above zero, and TalkBack read an amount that left
  the extra payments out.
- On the date fields TalkBack only said "button": it now reads which date it is and its value.
- The reminder of an installment paid from the app stayed among the notifications, and its "Mark as paid"
  replaced the amount and the date typed by the user. The reminders of what is settled, archived,
  deleted or renewed now go away, and the button never changes a payment already recorded.
- The daily check moved later for good every time the phone was off or asleep at nine in the morning,
  until the reminders came at any hour. It now goes back to nine after every run.
- Up to Android 12, notifications and widget were in the language of the phone instead of the one chosen
  in the app. The title of the widget was so on every version.
- The widget showed as overdue the installments recorded automatically, until the app was opened. After
  the phone changed between light and dark theme its amounts kept the old color, hard to read.
- Up to Android 12 the reminders looked on even when the notifications of the app were turned off in the
  system settings. The warning also goes away as soon as they are turned on again.
- With large text, in landscape or with the keyboard open, the dialogs (payment, extra payment, new rate,
  backup password, confirmations) were cut off, and the button of the lock screen could be out of reach:
  now they scroll.
- The app lock switch notices a screen lock set up in the system settings without leaving the page.
- Editing a loan created before version 1.2.0 could move its installments to an earlier day: from the 31st
  to the 28th, for example, when the first one fell in February. The due dates now stay as they are.
- A new rate can only start from an installment that exists: after an extra payment that shortened the
  schedule, one from a later installment did nothing.
- Entries without a counterparty no longer end with a separator, and the notification icon no longer shows
  the euro sign.
- Excel shows the accents of the CSV schedule correctly.
- Amounts can be typed with an apostrophe for the thousands on a phone set to a Swiss language (1'500.50).
- Wording: "1 month" instead of "1 months", "marzo de 2031" in Spanish and "março de 2031" in Portuguese,
  "Installment purchase" in American English, "entro aprile 2031" in Italian.
- A backup with impossible dates or amounts is refused instead of closing the app when it is shown.
- The privacy policy mentions subscriptions, the dot on the app icon and the messages sent to a borrower.
- Opening the app no longer shows for a moment "No debts yet" and a balance of zero.
- A long name no longer ends off the page of the PDF schedule.

## [1.6.0] - 2026-12-15

### Added
- The list shows the due dot on the icon of each debt or credit: amber when an installment is due
  today, redder with every day it is late, as on the app icon and in the detail.
- British English: "instalment", "colour", "amortisation" and dates such as "6 December 2026".
  The language setting lists every available language.
- French, German and Spanish translations, also selectable in the language setting.
- Brazilian Portuguese translation, with the local terms: parcela, CET and Tabela Price.

### Fixed
- The labels of the amount fields show the chosen currency instead of always "€".
- Percentages put the sign where the language does: "5%" in English and Italian, "5 %" in German,
  French and Spanish, also in the progress ring of a loan.
- More natural English in several places, for example "3 fewer installments", "Unarchive" and
  "Partial payment of €50 on…".

## [1.5.0] - 2026-12-13

### Changed
- Credits have their own categories: loan to family, loan to friends, business, sale in
  installments, rent, expenses paid for others and other. Debts keep theirs. A credit saved with a
  debt category keeps it.
- The name of a new credit suggests "Loan to Marco" instead of "Home mortgage"; in Italian the
  family loan is "Prestito in famiglia", which reads right for both debts and credits.
- The first run notice no longer says that the app is in development and may lose data. It states
  that the app is provided as is, without warranty and without liability for its use, and that
  the data stays on the device, so keeping a backup is up to the user. It is shown once more to
  those who accepted the previous text.

### Fixed
- With large text or on a narrow screen: the second pill of the summary panel no longer stretches
  the panel off the screen, loan names and amounts no longer shrink to one letter per line, and
  labels and values (loan data, income, bars, due dates, subscriptions) go one under the other
  when they do not fit side by side. The progress ring grows with the percentage, big amounts get
  smaller instead of breaking, long loan names stop at two lines in the top bar, the chart legend
  and the color swatches wrap, and the segments of a selector keep one height when a label wraps.
- The search field and the fields of the loan form stayed behind the keyboard while typing; now
  the page scrolls them above it. The "Scroll for more" hint hides while the keyboard is open.
- On the card of the next or of a late installment the Pay button had the color of the card and
  did not look like a button; it is now a filled button.
- The summary panel showed a warning sign next to the number of open loans even when nothing was
  late, and "0 open" with an empty list. The sign is now only for late installments, and with
  nothing open the panel shows just the total.
- "Colour" in the English settings is now "Color", like the rest of the American English texts.
- Percentages are written without a space before the sign (34.41%, 3,1%), as English and Italian
  write them.
- The months under the chart of the next 12 months are capital initials in Italian too.
- The amortization schedule cut the last digits of the amounts with large text: each column is now
  as wide as its widest amount, and the table scrolls sideways when it does not fit.
- The note of the amortization schedule (on screen and in the PDF) said "Amounts in euro" whatever
  the chosen currency; it now names the currency in use. "Amortisation" is spelled the American way.

## [1.4.0] - 2026-12-07

### Added
- Loan category "Taxes", for instalment plans with the tax authority.
- Loan categories "Salary-backed loan", "Credit card" and "Furniture and appliances".

### Fixed
- The subscription form offered the billing period twice, above and below the number field: the
  shortcuts are gone, and the number and its unit remain.

## [1.3.2] - 2026-12-07

### Changed
- The application ID is now `com.drsprojects.myinstalments`, the one used on Google Play. This version
  installs as a separate app: export a backup from the old one, restore it in the new one, then
  uninstall the old one.

## [1.3.1] - 2026-12-07

### Fixed
- The release build of 1.3.0 closed right after opening: the optimizer renamed the loan type used
  by the navigation routes, which look it up by name.

## [1.3.0] - 2026-12-07

### Added
- A dot on the app icon while an installment is due or late. It comes from a quiet notification
  whose color goes from amber to deep red over 14 days of delay (the launcher decides whether it
  uses that color). It can be turned off in Settings.
- Overdue installments are now notified again every 1, 3 or 7 days until they are settled, or never.
  Before, they were notified only for the first 3 days.

- Each loan has its own reminder, set when creating or editing it: the app setting, off, or 1, 3
  or 7 days before. "Off" also keeps that loan out of the icon dot.
- The same dot, from amber to red, in the page of a loan that is due or late.

### Changed
- The reminder settings are grouped with icons and moved to their own "Notifications" screen,
  reached from Settings. The reminders and the dot on the app icon are two separate cards: the dot
  works without the reminders.
- The privacy policy moved from Settings to About. About is redone: what the app promises about
  privacy, the privacy policy and the website. The link to the source code is gone.
- The reminder of a loan is a checkbox (on by default); when on, tick the app setting or any of
  1, 3 and 7 days before. A loan that is fully paid or archived never reminds.
- Overdue reminders are chosen as every day, every 3 days, every 7 days or never, and repeat until
  the installment is paid.
- Creating or editing a loan is split into four steps (details, terms, dates, options) with Next and
  Back; Next unlocks when the step is complete.
- With the app lock on, notifications no longer show names and amounts (the lock screen setting
  alone did not hide them once the phone was unlocked); turning the lock on removes the ones
  already posted. The cloud backup description now mentions the attached documents.
- Dates follow the order and the separators of the language (e.g. 03/07/2026 in English, 07/03/2026
  in Italian), always with a four digit year.
- A baseline profile ships with the app, so that the code of the app is compiled ahead of time at
  install.
- Database version 3 (a column for the reminder of each loan); existing data is kept.

## [1.2.0] - 2026-12-06

### Changed
- A cleaner home screen: filtering and sorting are two icon buttons next to the search field instead
  of two rows of chips. The filter button shows how many filters are on and has a "Clear filters"
  entry; the sort button marks the order in use.
- The entry form asks for the first installment date. The disbursement date is optional, behind a
  switch, and only refines the APRC; without it, it is taken as one month before the first
  installment.
- The search field says just "Search", so the text is no longer cut off.

### Fixed
- The first installment can now be due on the disbursement date. Only an earlier date is rejected.

## [1.1.1] - 2026-12-06

### Fixed
- Choosing a category on a phone: after the category sheet was dragged to its larger size, taps on
  the options did nothing. The picker is now a dialog with a scrolling list, for both debts and
  credits.

## [1.1.0] - 2026-12-06

### Added
- Recurring subscriptions with renewal date, monthly and yearly cost, reminders and backup support.
- The month in which the last open position ends, shown under the outstanding amount.
- A currency-neutral launcher icon with a dedicated themed (monochrome) layer.
- An About dialog with version and links, opened from the top bar menu.
- Choice of currency; numbers and CSV files follow the language.
- Category icons from Lucide.
- A separate notification channel for summaries, reminders at 9:00 and accessible switches.

### Changed
- Cloud backup is off by default and asks for a confirmation that says what is copied.
- Faster screens: schedules and summaries are remembered, and nothing recomputes while the app is in
  the background.
- Smaller release build with resource shrinking and a baseline profile.

### Fixed
- The debt-free month is never in the past while installments are overdue.
- An unknown stored currency code no longer crashes the settings screen.
- The launcher icon ring stays inside the safe zone.
- Dialogs survive rotation, text on the colored panels is readable, deleting a subscription asks for
  confirmation and new rates only apply to installments still to come.
- Each change to the ledger is written in one transaction and never overwrites payments already
  recorded by the user; imported numbers and file size are validated.

### Security
- The app lock fails closed on temporary errors, offers no mark-as-paid action while locked and
  hides the screen from the first frame.
- Backups use 600,000 PBKDF2 iterations and an authenticated header; older files stay readable.

## [1.0.1] - 2026-12-06

### Changed
- The release is signed with a key supplied by the build environment, so updates install over each
  other.

## [1.0.0] - 2026-12-06

First public release.

[1.7.1]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.7.0...v1.7.1
[1.7.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.6.0...v1.7.0
[1.6.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.5.0...v1.6.0
[1.5.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.4.0...v1.5.0
[1.4.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.3.2...v1.4.0
[1.3.2]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.3.1...v1.3.2
[1.3.1]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.3.0...v1.3.1
[1.3.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.1.1...v1.2.0
[1.1.1]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.0.1...v1.1.0
[1.0.1]: https://github.com/anto294/DebtCreditTrackerEU/compare/v1.0.0...v1.0.1
