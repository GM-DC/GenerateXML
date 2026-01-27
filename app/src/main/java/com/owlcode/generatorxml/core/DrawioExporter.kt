package com.owlcode.generatorxml.core

import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.*
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

object DrawioExporter {
    fun exportToDrawio(ast: Map<String, Any?>, outputFile: File): Boolean {
        try {
            val docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            val doc = docBuilder.newDocument()

            // mxfile
            val mxfile = doc.createElement("mxfile")
            doc.appendChild(mxfile)

            // diagram
            val diagram = doc.createElement("diagram")
            diagram.setAttribute("name", ast["meta"]?.let { (it as Map<*, *>) ["title"] as? String ?: "Diagram" } ?: "Diagram")
            mxfile.appendChild(diagram)

            // mxGraphModel
            val mxGraphModel = doc.createElement("mxGraphModel")
            diagram.appendChild(mxGraphModel)

            // root
            val root = doc.createElement("root")
            mxGraphModel.appendChild(root)

            // mxCell 0 (root)
            val cell0 = doc.createElement("mxCell")
            cell0.setAttribute("id", "0")
            root.appendChild(cell0)
            // mxCell 1 (layer)
            val cell1 = doc.createElement("mxCell")
            cell1.setAttribute("id", "1")
            cell1.setAttribute("parent", "0")
            root.appendChild(cell1)

            // Nodos
            val nodes = ast["nodes"] as? List<Map<String, Any?>> ?: emptyList()
            for (node in nodes) {
                val mxCell = doc.createElement("mxCell")
                val id = node["id"] as? String ?: continue
                val label = node["label"] as? String ?: ""
                mxCell.setAttribute("id", id)
                mxCell.setAttribute("value", label)
                mxCell.setAttribute("vertex", "1")
                mxCell.setAttribute("parent", "1")
                mxCell.setAttribute("style", styleForNode(node))
                // Geometry
                val geometry = doc.createElement("mxGeometry")
                geometry.setAttribute("x", (node["hints"] as? Map<*, *>)?.get("col")?.toString() ?: "0")
                geometry.setAttribute("y", (node["hints"] as? Map<*, *>)?.get("row")?.toString() ?: "0")
                geometry.setAttribute("width", "180")
                geometry.setAttribute("height", "60")
                geometry.setAttribute("as", "geometry")
                mxCell.appendChild(geometry)
                root.appendChild(mxCell)
            }

            // Edges
            val edges = ast["edges"] as? List<Map<String, Any?>> ?: emptyList()
            for (edge in edges) {
                val mxCell = doc.createElement("mxCell")
                val id = edge["id"] as? String ?: continue
                mxCell.setAttribute("id", id)
                mxCell.setAttribute("edge", "1")
                mxCell.setAttribute("parent", "1")
                mxCell.setAttribute("source", edge["from"] as? String ?: "")
                mxCell.setAttribute("target", edge["to"] as? String ?: "")
                mxCell.setAttribute("style", "endArrow=block;" )
                // Geometry
                val geometry = doc.createElement("mxGeometry")
                geometry.setAttribute("relative", "1")
                geometry.setAttribute("as", "geometry")
                mxCell.appendChild(geometry)
                root.appendChild(mxCell)
            }

            // Guardar XML
            val transformer = TransformerFactory.newInstance().newTransformer()
            transformer.setOutputProperty(OutputKeys.INDENT, "yes")
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            val source = DOMSource(doc)
            val result = StreamResult(OutputStreamWriter(FileOutputStream(outputFile), Charsets.UTF_8))
            transformer.transform(source, result)
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    private fun styleForNode(node: Map<String, Any?>): String {
        return when (node["style"]) {
            "header" -> "rounded=1;fillColor=#dae8fc;strokeColor=#6c8ebf;"
            "warning" -> "rounded=1;fillColor=#fff2cc;strokeColor=#d6b656;"
            "error" -> "rounded=1;fillColor=#f8cecc;strokeColor=#b85450;"
            "success" -> "rounded=1;fillColor=#d5e8d4;strokeColor=#82b366;"
            else -> "rounded=1;fillColor=#ffffff;strokeColor=#000000;"
        }
    }
}
