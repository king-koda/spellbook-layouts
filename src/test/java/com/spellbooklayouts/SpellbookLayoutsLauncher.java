package com.spellbooklayouts;

import java.awt.Frame;
import javax.swing.SwingUtilities;
import net.runelite.client.RuneLite;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginInstantiationException;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.ContainableFrame;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class SpellbookLayoutsLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(SpellbookLayoutsPlugin.class);
        RuneLite.main(args);
        enableDevelopmentPlugin(SpellbookLayoutsPlugin.class);
        setDevelopmentClientTitle("Spellbook Layouts");
    }


    private static void enableDevelopmentPlugin(Class<? extends Plugin> pluginClass) throws Exception
    {
        PluginManager pluginManager = RuneLite.getInjector().getInstance(PluginManager.class);
        Plugin plugin = pluginManager.getPlugins().stream()
            .filter(candidate -> candidate.getClass() == pluginClass)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Development plugin was not loaded: " + pluginClass.getName()));

        SwingUtilities.invokeAndWait(() ->
        {
            try
            {
                if (!pluginManager.isPluginEnabled(plugin))
                {
                    pluginManager.setPluginEnabled(plugin, true);
                }
                pluginManager.startPlugin(plugin);
                if (!pluginManager.isPluginActive(plugin))
                {
                    throw new IllegalStateException("Development plugin did not start: " + pluginClass.getName());
                }
                System.out.println("Development plugin active: " + pluginClass.getSimpleName());
            }
            catch (PluginInstantiationException exception)
            {
                throw new IllegalStateException("Failed to start development plugin: " + pluginClass.getName(), exception);
            }
        });
    }

    private static void setDevelopmentClientTitle(String pluginName)
    {
        SwingUtilities.invokeLater(() ->
        {
            for (Frame frame : Frame.getFrames())
            {
                if (!(frame instanceof ContainableFrame))
                {
                    continue;
                }

                String testSummary = System.getProperty("runelite.testSummary", "General smoke test");
                String suffix = " [" + pluginName + " | " + testSummary + "]";
                frame.addPropertyChangeListener("title", event ->
                {
                    String title = (String) event.getNewValue();
                    if (title != null && !title.endsWith(suffix))
                    {
                        frame.setTitle(title + suffix);
                    }
                });
                frame.setTitle(frame.getTitle() + suffix);
            }
        });
    }
}
