package com.happypuppy.memorylights

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class IosPrivacyManifestGuardTest {
    private val repoRoot: File by lazy {
        var dir: File = File(requireNotNull(System.getProperty("user.dir"))).canonicalFile
        while (dir.parentFile != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = requireNotNull(dir.parentFile)
        }
        dir
    }

    private val privacyManifestFile: File
        get() = File(repoRoot, "iosApp/iosApp/PrivacyInfo.xcprivacy")

    private val pbxprojFile: File
        get() = File(repoRoot, "iosApp/iosApp.xcodeproj/project.pbxproj")

    @Test
    fun privacyManifestExistsAndDeclaresNoTrackingOrDataCollection() {
        assertTrue("iosApp/iosApp/PrivacyInfo.xcprivacy must exist", privacyManifestFile.exists())

        val rootDict = parseTopLevelDict(privacyManifestFile)
        val entries = dictEntries(rootDict)

        val tracking = entries["NSPrivacyTracking"]
        assertNotNull("NSPrivacyTracking key must be present", tracking)
        assertEquals("NSPrivacyTracking must be false", "false", tracking!!.tagName)

        val trackingDomains = entries["NSPrivacyTrackingDomains"]
        assertNotNull("NSPrivacyTrackingDomains key must be present", trackingDomains)
        assertEquals("NSPrivacyTrackingDomains must be an array", "array", trackingDomains!!.tagName)
        assertTrue("NSPrivacyTrackingDomains must be empty", childElements(trackingDomains).isEmpty())

        val collectedData = entries["NSPrivacyCollectedDataTypes"]
        assertNotNull("NSPrivacyCollectedDataTypes key must be present", collectedData)
        assertEquals("NSPrivacyCollectedDataTypes must be an array", "array", collectedData!!.tagName)
        assertTrue("NSPrivacyCollectedDataTypes must be empty", childElements(collectedData).isEmpty())
    }

    @Test
    fun privacyManifestDeclaresRequiredReasonApis() {
        val rootDict = parseTopLevelDict(privacyManifestFile)
        val entries = dictEntries(rootDict)

        val apiTypesArray = entries["NSPrivacyAccessedAPITypes"]
        assertNotNull("NSPrivacyAccessedAPITypes key must be present", apiTypesArray)
        assertEquals("NSPrivacyAccessedAPITypes must be an array", "array", apiTypesArray!!.tagName)

        val declaredReasons = mutableMapOf<String, List<String>>()
        for (dictElement in childElements(apiTypesArray)) {
            assertEquals("Each API entry must be a dict", "dict", dictElement.tagName)
            val itemEntries = dictEntries(dictElement)
            val apiType = itemEntries["NSPrivacyAccessedAPIType"]?.textContent?.trim()
            assertNotNull("NSPrivacyAccessedAPIType must be present", apiType)
            val reasonsArray = itemEntries["NSPrivacyAccessedAPITypeReasons"]
            assertNotNull("NSPrivacyAccessedAPITypeReasons must be present for $apiType", reasonsArray)
            val reasons = childElements(reasonsArray!!)
                .filter { it.tagName == "string" }
                .map { it.textContent.trim() }
            declaredReasons[apiType!!] = reasons
        }

        assertEquals(
            "FileTimestamp required-reason API must declare C617.1",
            listOf("C617.1"),
            declaredReasons["NSPrivacyAccessedAPICategoryFileTimestamp"],
        )
        assertEquals(
            "SystemBootTime required-reason API must declare 35F9.1",
            listOf("35F9.1"),
            declaredReasons["NSPrivacyAccessedAPICategorySystemBootTime"],
        )
    }

    @Test
    fun xcodeProjectBundlesPrivacyManifestInResources() {
        assertTrue("project.pbxproj must exist", pbxprojFile.exists())
        val content = pbxprojFile.readText()

        val fileRefSection = extractSection(content, "PBXFileReference")
        val fileRefMatch = Regex("""([0-9A-F]{24})\s*/\*\s*PrivacyInfo\.xcprivacy\s*\*/\s*=\s*\{[^}]*path = PrivacyInfo\.xcprivacy;[^}]*\}""")
            .find(fileRefSection)
        assertNotNull("PBXFileReference must declare PrivacyInfo.xcprivacy", fileRefMatch)
        val fileRefId = fileRefMatch!!.groupValues[1]

        val buildFileSection = extractSection(content, "PBXBuildFile")
        val buildFileMatch = Regex("""([0-9A-F]{24})\s*/\*\s*PrivacyInfo\.xcprivacy in Resources\s*\*/\s*=\s*\{[^}]*fileRef = $fileRefId\b[^}]*\}""")
            .find(buildFileSection)
        assertNotNull("PBXBuildFile must reference PrivacyInfo.xcprivacy fileRef $fileRefId", buildFileMatch)
        val buildFileId = buildFileMatch!!.groupValues[1]

        val resourcesPhaseSection = extractSection(content, "PBXResourcesBuildPhase")
        assertTrue(
            "PBXResourcesBuildPhase must include $buildFileId /* PrivacyInfo.xcprivacy in Resources */",
            Regex("""$buildFileId\s*/\*\s*PrivacyInfo\.xcprivacy in Resources\s*\*/""").containsMatchIn(resourcesPhaseSection),
        )
    }

    private fun parseTopLevelDict(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }
        val doc = factory.newDocumentBuilder().parse(file)
        val root = doc.documentElement
        assertEquals("Root tag must be plist", "plist", root.tagName)
        return childElements(root).firstOrNull { it.tagName == "dict" }
            ?: error("Top-level <dict> not found in ${file.path}")
    }

    private fun dictEntries(dict: Element): Map<String, Element> {
        val children = childElements(dict)
        assertEquals("Plist dict must have even number of key/value elements", 0, children.size % 2)
        val map = LinkedHashMap<String, Element>()
        var i = 0
        while (i < children.size) {
            assertEquals("Expected <key> element at index $i", "key", children[i].tagName)
            map[children[i].textContent.trim()] = children[i + 1]
            i += 2
        }
        return map
    }

    private fun childElements(parent: Element): List<Element> {
        val result = mutableListOf<Element>()
        val nodes = parent.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            if (node is Element) result.add(node)
        }
        return result
    }

    private fun extractSection(pbxproj: String, sectionName: String): String {
        val startMarker = "/* Begin $sectionName section */"
        val endMarker = "/* End $sectionName section */"
        val start = pbxproj.indexOf(startMarker)
        val end = pbxproj.indexOf(endMarker)
        assertTrue("Missing $sectionName section in project.pbxproj", start >= 0 && end > start)
        return pbxproj.substring(start, end)
    }
}
