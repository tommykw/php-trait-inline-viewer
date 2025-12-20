package com.github.tommykw.phptraitinlineviewer

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.php.lang.psi.PhpFile
import com.jetbrains.php.lang.psi.elements.PhpClass
import com.jetbrains.php.lang.psi.elements.PhpTraitUseRule

class TraitInlineViewerAction : AnAction() {
    override fun update(event: AnActionEvent) {
        event.presentation.text = "View PHP Trait Inline"

        val psiFile = event.getData(CommonDataKeys.PSI_FILE)
        val editor = event.getData(CommonDataKeys.EDITOR)
        val isPhpFile = psiFile is PhpFile

        event.presentation.isVisible = isPhpFile

        if (!isPhpFile || editor == null) {
            event.presentation.isEnabled = false
            event.presentation.description = "Available only inside PHP editors."
            return
        }

        // Check if cursor is in or near a PHP trait use
        val element = psiFile.findElementAt(editor.caretModel.offset)
        val traitUseRule = element?.let { PsiTreeUtil.getParentOfType(it, PhpTraitUseRule::class.java) }
        val phpClass = traitUseRule?.let { PsiTreeUtil.getParentOfType(it, PhpClass::class.java) }
            ?: element?.let { PsiTreeUtil.getParentOfType(it, PhpClass::class.java) }

        if (phpClass == null) {
            event.presentation.isEnabled = false
            event.presentation.description = "Place the caret inside a PHP class."
            return
        }

        val hasTraitUses = phpClass.traitUseRules()?.isEmpty == false
        event.presentation.isEnabled = hasTraitUses
        event.presentation.description = if (hasTraitUses) {
            "Open an inline view of ${phpClass.name ?: "this class"} with merged traits."
        } else {
            "No trait use statements found in ${phpClass.name ?: "this class"}."
        }
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val editor = event.getData(CommonDataKeys.EDITOR)
        val psiFile = event.getData(CommonDataKeys.PSI_FILE)

        if (psiFile !is PhpFile || editor == null) {
            TraitInlineNotifier.warn(project, "Place the caret inside a PHP editor before running this action.")
            return
        }

        val element = psiFile.findElementAt(editor.caretModel.offset)

        if (element == null) {
            TraitInlineNotifier.warn(project, "Could not locate PSI element at the caret position.")
            return
        }

        val phpClass = PsiTreeUtil.getParentOfType(element, PhpClass::class.java)
        if (phpClass == null) {
            TraitInlineNotifier.warn(project, "This action must be triggered from inside a PHP class.")
            return
        }

        if (phpClass.traitUseRules()?.isEmpty != false) {
            TraitInlineNotifier.warn(project, "${phpClass.name ?: "This class"} does not use any traits.")
            return
        }

        val merged = TraitMerger.mergeClassWithTraits(phpClass)
        TraitInlineFileOpener.open(project, merged, phpClass.name ?: "Unknown")
    }
}
