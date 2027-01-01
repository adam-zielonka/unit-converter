package pro.adamzielonka.converter.core.model

import it.krzeminski.snakeyaml.engine.kmp.api.Dump
import it.krzeminski.snakeyaml.engine.kmp.api.DumpSettings
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.api.StreamDataWriter
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Compose
import it.krzeminski.snakeyaml.engine.kmp.common.FlowStyle
import it.krzeminski.snakeyaml.engine.kmp.common.ScalarStyle
import it.krzeminski.snakeyaml.engine.kmp.exceptions.MarkedYamlEngineException
import it.krzeminski.snakeyaml.engine.kmp.exceptions.YamlEngineException
import it.krzeminski.snakeyaml.engine.kmp.nodes.MappingNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Node
import it.krzeminski.snakeyaml.engine.kmp.nodes.NodeTuple
import it.krzeminski.snakeyaml.engine.kmp.nodes.ScalarNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.SequenceNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Tag
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral

/** The text is not YAML, or uses something that has no counterpart in JSON. */
internal class YamlException(message: String) : IllegalArgumentException(message)

/**
 * Reads YAML 1.2 into the same tree a JSON file gives, and writes such a tree as YAML.
 * Numbers keep the digits they were written with, so nothing is rounded on the way.
 */
internal object Yaml {

    /** Keys that are not texts are let through, so that they are reported here, with their line. */
    private val loadSettings = LoadSettings(label = "converter", allowNonScalarKeys = true)

    private val dumpSettings = DumpSettings(
        indent = 2,
        indicatorIndent = 2,
        indentWithIndicator = true,
        width = 100,
    )

    /** @throws YamlException with the line of the problem when it is known. */
    fun parse(text: String): JsonElement {
        val root = try {
            Compose(loadSettings).compose(text)
        } catch (exception: MarkedYamlEngineException) {
            val line = (exception.problemMark ?: exception.contextMark)?.let { "Line ${it.line + 1}: " }.orEmpty()
            throw YamlException(line + exception.problem)
        } catch (exception: YamlEngineException) {
            throw YamlException(exception.message.orEmpty().lineSequence().first())
        }
        return if (root == null) JsonNull else Reader().read(root)
    }

    fun print(element: JsonElement): String {
        val output = StringBuilder()
        Dump(dumpSettings).dumpNode(
            node(element),
            object : StreamDataWriter {
                override fun write(str: String) {
                    output.append(str)
                }

                override fun write(str: String, off: Int, len: Int) {
                    output.append(str, off, off + len)
                }
            },
        )
        return output.toString()
    }

    private class Reader {
        /** Nodes being read, to notice an anchor that contains itself. */
        private val open = mutableListOf<Node>()

        /** Aliases can repeat a node any number of times, so the size of the result is what is limited. */
        private var size = 0

        fun read(node: Node): JsonElement {
            if (++size > MAX_ELEMENTS) throw YamlException("The document is too large")
            if (open.any { it === node }) throw problem(node, "An anchor must not contain itself")
            return when (node) {
                is ScalarNode -> scalar(node)
                is SequenceNode -> nested(node) { JsonArray(node.value.map(::read)) }
                is MappingNode -> nested(node) { JsonObject(entries(node)) }
                else -> throw problem(node, "Unexpected content")
            }
        }

        private fun <T> nested(node: Node, read: () -> T): T {
            open += node
            return read().also { open.removeLast() }
        }

        /** Merge keys (`<<`) are already resolved by the library when it builds the tree. */
        private fun entries(node: MappingNode): Map<String, JsonElement> {
            val entries = LinkedHashMap<String, JsonElement>()
            for (tuple in node.value) {
                val key = tuple.keyNode as? ScalarNode ?: throw problem(tuple.keyNode, "A key must be a text")
                if (entries.put(key.value, read(tuple.valueNode)) != null) throw problem(key, "Duplicate key '${key.value}'")
            }
            return entries
        }

        @OptIn(ExperimentalSerializationApi::class)
        private fun scalar(node: ScalarNode): JsonElement = when (node.tag) {
            Tag.STR -> JsonPrimitive(node.value)
            Tag.NULL -> JsonNull
            Tag.BOOL -> JsonPrimitive(node.value.lowercase() == "true")
            Tag.INT, Tag.FLOAT -> JsonUnquotedLiteral(number(node))
            else -> throw problem(node, "Unsupported tag ${node.tag}")
        }

        /** The number in the notation of JSON: `+.5` is `0.5`, `0x1F` is `31`. */
        private fun number(node: ScalarNode): String {
            val text = node.value
            val negative = text.startsWith('-')
            val digits = text.trimStart('+', '-')
            val magnitude = when {
                DECIMAL.matches(digits) -> {
                    val (whole, fraction, exponent) = DECIMAL.matchEntire(digits)!!.destructured
                    val integer = whole.trimStart('0').ifEmpty { "0" }
                    val point = if (fraction.isEmpty() && "." !in digits) "" else "." + fraction.ifEmpty { "0" }
                    integer + point + exponent
                }
                digits.startsWith("0x") -> digits.drop(2).toULongOrNull(16)?.toString()
                digits.startsWith("0o") -> digits.drop(2).toULongOrNull(8)?.toString()
                else -> null
            } ?: throw problem(node, "'$text' is not a number a converter can use")
            return if (negative) "-$magnitude" else magnitude
        }

        private fun problem(node: Node, message: String): YamlException =
            YamlException(node.startMark?.let { "Line ${it.line + 1}: " }.orEmpty() + message)
    }

    private fun node(element: JsonElement): Node = when (element) {
        is JsonNull -> ScalarNode(Tag.NULL, "null", ScalarStyle.PLAIN)
        is JsonPrimitive -> when {
            // The writer falls back to quotes on its own where plain text would be read as something else.
            element.isString -> ScalarNode(Tag.STR, element.content, if ('\n' in element.content) ScalarStyle.DOUBLE_QUOTED else ScalarStyle.PLAIN)
            element.content == "true" || element.content == "false" -> ScalarNode(Tag.BOOL, element.content, ScalarStyle.PLAIN)
            element.content.any { it == '.' || it == 'e' || it == 'E' } -> ScalarNode(Tag.FLOAT, element.content, ScalarStyle.PLAIN)
            else -> ScalarNode(Tag.INT, element.content, ScalarStyle.PLAIN)
        }
        // A list of plain values, such as the prefixes of a unit, reads best on one line.
        is JsonArray -> SequenceNode(
            Tag.SEQ,
            element.map(::node),
            if (element.all { it is JsonPrimitive }) FlowStyle.FLOW else FlowStyle.BLOCK,
        )
        is JsonObject -> MappingNode(
            Tag.MAP,
            element.map { (key, value) -> NodeTuple(ScalarNode(Tag.STR, key, ScalarStyle.PLAIN), node(value)) },
            if (element.isEmpty()) FlowStyle.FLOW else FlowStyle.BLOCK,
        )
    }

    private val DECIMAL = Regex("""([0-9]*)\.?([0-9]*)([eE][-+]?[0-9]+)?""")
    private const val MAX_ELEMENTS = 200_000
}
