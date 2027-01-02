/*
 *     Copyright 2026, Christopher Alan Mosher, New York, New York, USA, <cmosher01@gmail.com>.
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.cmosher01.genealogy.xy;

import dev.cmosher01.genealogy.xy.genealogy.*;
import lombok.*;

import javax.swing.*;
import java.lang.reflect.InvocationTargetException;
import java.util.List;


public class FamilyTreeXyEditorApplication {
    public void run(final @NonNull List<@NonNull String> args) throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(() -> mainMvc(args));
    }

    private void mainMvc(final @NonNull List<@NonNull String> args) {
        postSwingSetup();

        // MODEL
        val modelCommandLineArgs = new CommandLineArgsModel(args);
        val modelZoomPan = new ZoomPanModel();
        val modelStatusBar = new StatusBarModel(modelZoomPan);
        val modelDragSelection = new DragSelectionModel();
        val modelFont = new FontModel();
        val modelPage = new PageModel();
        val modelDocument = new DocumentModel(modelFont, modelPage);

        // VIEW
        val viewMouse = new MouseView();
        val viewStatusBar = new StatusBarView(modelStatusBar);
        val viewAxes = new AxesView(modelZoomPan);
        val viewZoomPan = new ZoomPanView(modelZoomPan);
        val viewChart = new DocumentView(modelDocument, modelZoomPan);
        val viewDragSelection = new DragSelectionView(modelDragSelection);
        val viewPage = new PageView(modelPage);
        val viewMain = new MainView(modelZoomPan, viewZoomPan, modelDocument, viewChart, viewDragSelection, viewAxes, viewPage);
        val viewMenu = new MenuView(modelDocument, modelPage);
        val viewFrame = new FrameView(modelDocument, viewMenu, viewMouse, viewMain, viewStatusBar);

        // CONTROLLER
        val controllerZoomPanMouse = new ZoomPanMouseController(modelZoomPan);
        val controllerChartMouse = new ChartMouseController(modelZoomPan, modelDocument, viewMenu);
        val controllerChartCommand = new ChartCommandController(modelZoomPan, modelDocument, modelPage, viewMain, viewMenu, viewFrame, viewStatusBar);
        val controllerDragSelection = new DragSelectionController<>(modelDragSelection, modelDocument, modelZoomPan, viewMenu);
        val controllerStatusBar = new StatusBarController(modelStatusBar, viewStatusBar, viewMain);
        val controllerCommands = new CommandController(viewFrame, viewMenu);
        val controllerDocument = new DocumentController(modelDocument, modelZoomPan, viewFrame, viewMenu, viewMain, viewChart, controllerChartCommand);
        val controllerQuit = new QuitController(controllerDocument, viewFrame, modelDocument, controllerStatusBar);
        val controllerKill = new KillController(controllerDocument, controllerQuit);
        val controllerDesktop = new DesktopController(controllerCommands, controllerDocument, controllerQuit);
        val controllerMenu = new MenuController(viewMenu, controllerDocument, controllerCommands, controllerQuit, controllerChartCommand);
        val controllerMouse = new MouseController(viewMouse, viewMain, viewFrame, viewStatusBar, modelZoomPan, controllerZoomPanMouse, modelStatusBar, controllerChartMouse, controllerDragSelection);

        viewFrame.display();
        viewMenu.refresh();
    }





    @SneakyThrows
    private static void postSwingSetup() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (final Throwable e) {
            JFrame.setDefaultLookAndFeelDecorated(true);
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        }
    }
}
