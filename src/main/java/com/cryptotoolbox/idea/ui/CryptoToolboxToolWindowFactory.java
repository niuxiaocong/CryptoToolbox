package com.cryptotoolbox.idea.ui;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

/**
 * Registers the Crypto Toolbox content inside the IDE tool window.
 */
public class CryptoToolboxToolWindowFactory implements ToolWindowFactory {
    public static final String TOOL_WINDOW_ID = "Crypto Toolbox";

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        CryptoToolboxPanel panel = new CryptoToolboxPanel(project);
        Content content = ContentFactory.getInstance().createContent(panel, "", false);
        content.setDisposer(panel);
        toolWindow.getContentManager().addContent(content);
    }
}
