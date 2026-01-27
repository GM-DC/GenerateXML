package com.owlcode.generatorxml.core

import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import com.owlcode.generatorxml.core.export.StyleRegistry
import com.owlcode.generatorxml.core.layout.LayoutConfig
import com.owlcode.generatorxml.core.layout.LayoutEngine
import com.owlcode.generatorxml.core.layout.LayoutEngineTB

object DrawioExporter {

    private fun extractLayout(ast: Map<String, Any?>): LayoutConfig {
        val diagramObj = ast["diagram"] as? Map<String, Any?> ?: emptyMap()
        val layout = diagramObj["layout"] as? Map<String, Any?> ?: emptyMap()
        val direction = (layout["direction"] as? String) ?: "TB"
        val spacing = layout["spacing"] as? Map<String, Any?> ?: emptyMap()
        val spaceX = (spacing["x"] as? Number)?.toInt() ?: 80
        val spaceY = (spacing["y"] as? Number)?.toInt() ?: 60
        val nodeConf = layout["node"] as? Map<String, Any?> ?: emptyMap()
        val nodeW = (nodeConf["width"] as? Number)?.toInt() ?: 180
        val nodeH = (nodeConf["height"] as? Number)?.toInt() ?: 60
        return LayoutConfig(direction, spaceX, spaceY, nodeW, nodeH)
    }

    fun exportToDrawio(ast: Map<String, Any?>, outputFile: File): Boolean {
        return try {
            val doc = newDocument()
            val mxfile = createMxfile(doc)
            val title = ((ast["meta"] as? Map<*, *>)?.get("title") as? String) ?: "Diagram"
            val diagram = createDiagram(doc, mxfile, title)
            val mxGraphModel = createGraphModel(doc, diagram)
            val root = createRoot(doc, mxGraphModel)
            appendBaseLayer(doc, root)

            val layout = extractLayout(ast)
            val nodes = ast["nodes"] as? List<Map<String, Any?>> ?: emptyList()
            val edges = ast["edges"] as? List<Map<String, Any?>> ?: emptyList()

            val engine: LayoutEngine = when (layout.direction) {
                "TB" -> LayoutEngineTB()
                // future: "LR" -> LayoutEngineLR()
                else -> LayoutEngineTB()
            }
            val positions = engine.computePositions(nodes, edges, layout)

            emitNodes(doc, root, nodes, positions, layout)
            emitEdges(doc, root, edges)

            writeXml(doc, outputFile)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Document and skeleton
    private fun newDocument(): Document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument()

    private fun createMxfile(doc: Document): Element = doc.createElement("mxfile").also { doc.appendChild(it) }

    private fun createDiagram(doc: Document, mxfile: Element, name: String): Element =
        doc.createElement("diagram").also {
            it.setAttribute("name", name)
            mxfile.appendChild(it)
        }

    private fun createGraphModel(doc: Document, diagram: Element): Element =
        doc.createElement("mxGraphModel").also { diagram.appendChild(it) }

    private fun createRoot(doc: Document, mxGraphModel: Element): Element =
        doc.createElement("root").also { mxGraphModel.appendChild(it) }

    private fun appendBaseLayer(doc: Document, root: Element) {
        doc.createElement("mxCell").apply { setAttribute("id", "0") }.also { root.appendChild(it) }
        doc.createElement("mxCell").apply {
            setAttribute("id", "1")
            setAttribute("parent", "0")
        }.also { root.appendChild(it) }
    }

    // Emitters
    private fun emitNodes(
        doc: Document,
        root: Element,
        nodes: List<Map<String, Any?>>,
        positions: Map<String, Pair<Int, Int>>,
        cfg: LayoutConfig
    ) {
        nodes.forEach { node ->
            val id = node["id"] as? String ?: return@forEach
            val label = node["label"] as? String ?: ""
            val mxCell = doc.createElement("mxCell")
            mxCell.setAttribute("id", id)
            mxCell.setAttribute("value", label)
            mxCell.setAttribute("vertex", "1")
            mxCell.setAttribute("parent", "1")
            mxCell.setAttribute("style", StyleRegistry.styleForNode(node["style"] as? String, node["kind"] as? String))

            val geometry = doc.createElement("mxGeometry")
            val p = positions[id] ?: (cfg.padX to cfg.padY)
            geometry.setAttribute("x", p.first.toString())
            geometry.setAttribute("y", p.second.toString())
            geometry.setAttribute("width", cfg.nodeW.toString())
            geometry.setAttribute("height", cfg.nodeH.toString())
            geometry.setAttribute("as", "geometry")
            mxCell.appendChild(geometry)
            root.appendChild(mxCell)
        }
    }

    private fun emitEdges(doc: Document, root: Element, edges: List<Map<String, Any?>>) {
        edges.forEach { edge ->
            val id = edge["id"] as? String ?: return@forEach
            val mxCell = doc.createElement("mxCell")
            mxCell.setAttribute("id", id)
            (edge["label"] as? String)?.let { mxCell.setAttribute("value", it) }
            mxCell.setAttribute("edge", "1")
            mxCell.setAttribute("parent", "1")
            mxCell.setAttribute("source", edge["from"] as? String ?: "")
            mxCell.setAttribute("target", edge["to"] as? String ?: "")
            mxCell.setAttribute("style", "endArrow=block;")
            val geometry = doc.createElement("mxGeometry")
            geometry.setAttribute("relative", "1")
            geometry.setAttribute("as", "geometry")
            mxCell.appendChild(geometry)
            root.appendChild(mxCell)
        }
    }

    // Writer
    private fun writeXml(doc: Document, outputFile: File) {
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.INDENT, "yes")
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        }
        val source = DOMSource(doc)
        val result = StreamResult(OutputStreamWriter(FileOutputStream(outputFile), Charsets.UTF_8))
        transformer.transform(source, result)
    }
}
