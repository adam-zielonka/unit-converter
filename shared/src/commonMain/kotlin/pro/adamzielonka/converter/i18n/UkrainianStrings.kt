package pro.adamzielonka.converter.i18n

import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterIssue

object UkrainianStrings : Strings {
    override val languageCode = "uk"
    override val languageName = "Українська"

    override val appName = "Конвертер одиниць"
    override val tagline = "Конвертуйте все"

    override val converters = "Конвертери"
    override val manageConverters = "Керування конвертерами"
    override val settings = "Налаштування"
    override val openMenu = "Відкрити меню"
    override val back = "Назад"
    override val moreOptions = "Більше опцій"
    override val close = "Закрити"
    override val cancel = "Скасувати"
    override val save = "Зберегти"
    override val delete = "Видалити"
    override val search = "Пошук"

    override val selectUnit = "Виберіть одиницю"
    override val searchUnits = "Пошук одиниць"
    override val nothingFound = "Нічого не знайдено"
    override val allUnits = "Усі одиниці"
    override val swapUnits = "Поміняти одиниці місцями"
    override val copyResult = "Копіювати результат"
    override fun copied(text: String) = "Скопійовано: ${text}"
    override val undefinedResult = "Не визначено"
    override val approximately = "приблизно"
    override val keyBackspace = "Видалити останню цифру"
    override val keyClear = "Очистити"
    override val keySign = "Змінити знак"
    override val keySeparator = "Десятковий роздільник"
    override val editThisConverter = "Редагувати цей конвертер"
    override val noConvertersTitle = "Немає конвертерів"
    override val noConvertersText = "Усі конвертери прибрано зі списку. Відновіть один із них або створіть власний."

    override val appearance = "Вигляд"
    override val theme = "Тема"
    override val themeSystem = "Системна"
    override val themeLight = "Світла"
    override val themeDark = "Темна"
    override val colors = "Кольори"
    override fun paletteName(palette: Palette) = when (palette) {
        Palette.Dynamic -> "Шпалери"
        Palette.Blue -> "Синій"
        Palette.Red -> "Червоний"
        Palette.Green -> "Зелений"
        Palette.Grey -> "Сірий"
        Palette.Yellow -> "Жовтий"
    }
    override val numbers = "Числа"
    override val decimalSeparator = "Десятковий роздільник"
    override val separatorSystem = "Системний"
    override val separatorDot = "Крапка"
    override val separatorComma = "Кома"
    override val precision = "Точність"
    override fun significantDigits(count: Int): String {
        val lastTwo = count % 100
        val last = count % 10
        return when {
            last == 1 && lastTwo != 11 -> "${count} значуща цифра"
            last in 2..4 && lastTwo !in 12..14 -> "${count} значущі цифри"
            else -> "${count} значущих цифр"
        }
    }
    override val groupDigits = "Групувати цифри"
    override val groupDigitsDescription = "Писати 1 000 000 замість 1000000"
    override val language = "Мова"
    override val languageSystem = "Системна"
    override val about = "Про застосунок"
    override val version = "Версія"
    override val website = "Вебсайт"
    override val sourceCode = "Вихідний код"
    override val webVersion = "Вебверсія"

    override val newConverter = "Новий конвертер"
    override val importFromFile = "Імпортувати з файлу"
    override val moveUp = "Перемістити вгору"
    override val moveDown = "Перемістити вниз"
    override val edit = "Редагувати"
    override val duplicate = "Дублювати"
    override val exportToFile = "Експортувати у файл"
    override val removeFromList = "Прибрати зі списку"
    override val restoreOriginal = "Відновити оригінал"
    override val kindCustom = "Власний"
    override val kindModified = "Змінений"
    override fun unitCount(count: Int): String {
        val lastTwo = count % 100
        val last = count % 10
        return when {
            last == 1 && lastTwo != 11 -> "${count} одиниця"
            last in 2..4 && lastTwo !in 12..14 -> "${count} одиниці"
            else -> "${count} одиниць"
        }
    }
    override val hiddenConverters = "Прибрані зі списку"
    override val restore = "Відновити"
    override val restoreDefaults = "Відновити стандартні"
    override val restoreDefaultsText = "Ваші власні конвертери та всі зміни у вбудованих буде видалено."
    override fun deleteConverterTitle(name: String) = "Видалити конвертер «${name}»?"
    override fun restoreOriginalTitle(name: String) = "Відновити оригінал конвертера «${name}»?"
    override val restoreOriginalText = "Ваші зміни в цьому конвертері буде видалено."
    override val deleteConverterText = "Конвертер буде видалено назавжди. Якщо він ще може знадобитися, спершу експортуйте його."
    override fun copyOf(name: String) = "${name} (копія)"
    override fun imported(name: String) = "Імпортовано: ${name}"
    override fun exported(name: String) = "Збережено: ${name}"
    override val exportFailed = "Не вдалося зберегти файл"
    override val fileUnreadable = "Не вдалося прочитати файл"

    override val editConverter = "Редагувати конвертер"
    override val converterName = "Назва"
    override val namesLanguage = "Мова назв"
    override val addLanguage = "Додати мову"
    override val languageCodeLabel = "Код мови, напр. de"
    override val icon = "Значок"
    override val moreIcons = "Більше значків"
    override val fewerIcons = "Менше значків"
    override val units = "Одиниці"
    override val addUnit = "Додати одиницю"
    override val unitOrder = "Порядок одиниць"
    override val defaultUnits = "Одиниці, які показуються спочатку"
    override val firstUnit = "Перша одиниця"
    override val secondUnit = "Друга одиниця"
    override fun editAs(format: String) = "Редагувати як ${format}"
    override val apply = "Застосувати"
    override val discardChangesTitle = "Відхилити зміни?"
    override val discardChangesText = "Зміни в цьому конвертері ще не збережено."
    override val discard = "Відхилити"
    override val keepEditing = "Редагувати далі"
    override val unnamed = "Без назви"

    override val editUnit = "Редагувати одиницю"
    override val symbol = "Позначення"
    override val unitName = "Назва"
    override val prefixPlaceholderHint = "Напишіть {prefix} там, де має бути назва префікса, напр. квадратний {prefix}метр"
    override val relation = "Співвідношення з базовою одиницею"
    override val relationBase = "Базова"
    override val relationFactor = "Множник"
    override val relationFormula = "Формула"
    override val relationBaseDescription = "Інші одиниці визначаються відносно цієї."
    override fun factorLabel(symbol: String, base: String) = "1 ${symbol} у ${base}"
    override val factorHint = "Число або вираз, напр. 0,3048 або 1852/3600"
    override val formulaLabel = "Формула"
    override fun formulaHint(symbol: String, base: String) = "напр. ${base} = (${symbol} - 32) * 5/9"
    override val prefixes = "Префікси"
    override val allPrefixes = "Усі префікси"
    override val customPrefix = "власний"
    override val prefixPower = "Степінь префікса"
    override val prefixPowerLinear = "Звичайний"
    override val prefixPowerSquare = "Квадрат"
    override val prefixPowerCubic = "Куб"
    override val deleteUnit = "Видалити одиницю"
    override val baseUnitBadge = "базова одиниця"

    override fun issue(issue: ConverterIssue): String = when (issue) {
        ConverterIssue.NoUnits -> "Додайте принаймні одну одиницю."
        is ConverterIssue.EmptySymbol -> "Одиниця № ${issue.unitIndex + 1} не має позначення."
        is ConverterIssue.DuplicateSymbol -> "Позначення ${issue.symbol} використано більше одного разу."
        is ConverterIssue.FactorAndFormula -> "${issue.symbol}: вкажіть або множник, або формулу, але не обидва одразу."
        is ConverterIssue.InvalidFactor -> "${issue.symbol}: ${formulaError(issue.error)}"
        is ConverterIssue.InvalidFormula -> "${issue.symbol}: ${formulaError(issue.error)}"
        is ConverterIssue.UnknownPrefix -> "${issue.symbol}: ${issue.prefix} не є стандартним префіксом."
        is ConverterIssue.InvalidPrefixFactor -> "${issue.symbol}: префікс ${issue.prefix}: ${formulaError(issue.error)}"
        is ConverterIssue.InvalidPrefixPower -> "${issue.symbol}: степінь префікса має бути від 1 до 9."
    }

    override fun formulaError(error: FormulaError): String = when (error) {
        FormulaError.Syntax -> "Вираз неповний."
        FormulaError.UnknownSymbol -> "Використовуйте лише числа та позначення цієї одиниці й базової одиниці."
        FormulaError.DivisionByZero -> "У виразі є ділення на нуль."
        FormulaError.ExponentNotInteger -> "Показник степеня має бути цілим числом."
        FormulaError.NotConstant -> "Тут має бути число, без позначень одиниць."
        FormulaError.NotLinear -> "Залежність надто складна. Використайте одиницю один раз, з діями + − × ÷."
        FormulaError.NotInvertible -> "Результат має залежати від одиниці й не може дорівнювати нулю."
        FormulaError.InvalidEquation -> "Ліворуч від знака = напишіть лише одиницю або базову одиницю."
    }

    override fun fileError(error: ConverterFileError): String = when (error) {
        is ConverterFileError.NotAConverter -> "Цей файл не є конвертером."
        is ConverterFileError.UnsupportedFormat -> "Для цього файлу потрібна новіша версія застосунку."
        is ConverterFileError.Invalid -> error.issues.take(3).joinToString(" ") { issue(it) }
    }
}
