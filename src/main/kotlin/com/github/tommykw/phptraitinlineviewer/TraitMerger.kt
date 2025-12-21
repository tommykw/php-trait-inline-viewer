package com.github.tommykw.phptraitinlineviewer

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.testFramework.LightVirtualFile
import com.jetbrains.php.lang.PhpFileType
import com.jetbrains.php.lang.psi.elements.PhpClass

object TraitMerger {
    fun mergeClassWithTraits(phpClass: PhpClass): String {
        return buildString {
            append("<?php\n\n")
            append("class ${phpClass.name}Merged {\n")

            val traits = phpClass.traits

            for (trait in traits) {
                append("    // ===== Trait: ${trait.name} =====\n\n")

                for (method in trait.methods) {
                    append("    ")
                    append(method.text.replace("\n", "\n    "))
                    append("\n\n")
                }

                for (field in trait.fields) {
                    append("    ")
                    append(field.text.replace("\n", "\n    "))
                    append("\n\n")
                }
            }

            append("}\n")
        }
    }
}

object TraitInlineFileOpener {
    fun open(project: Project, content: String, originalClassName: String) {
        val file = LightVirtualFile(
            "${originalClassName}_InlineTraits.php",
            PhpFileType.INSTANCE,
            content
        )
        file.isWritable = false

        FileEditorManager.getInstance(project).openFile(file, true)
    }
}