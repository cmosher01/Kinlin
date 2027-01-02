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

import dev.cmosher01.genealogy.xy.genealogy.ChartCommandController;
import lombok.NonNull;

/**
 * Configures the menu items (in the menu view) with the actions to run (in the appropriate controller).
 */
public class MenuController {
    public MenuController(final @NonNull MenuView view, final @NonNull DocumentController controllerDocument, final @NonNull CommandController controllerCommand, final @NonNull QuitController controllerQuit, final @NonNull ChartCommandController controllerChart) {
        view.setNew(controllerCommand::newFile);
        view.setOpen(controllerDocument::open);
        view.setClose(controllerDocument::close);
        view.setSave(controllerDocument::save);
        view.setSaveAs(controllerDocument::saveAs);
        view.setExportMod(controllerChart::exportMod);
        view.setExportAll(controllerChart::exportAll);
        view.setPageSetup(controllerChart::pageSetup);
        view.setPrint(controllerChart::exportPdf);
        view.setQuit(controllerQuit::quit);

        view.setUndo(controllerChart::undo);
        view.setRedo(controllerChart::redo);
        view.setCut(controllerCommand::cut);
        view.setCopy(controllerCommand::copy);
        view.setPaste(controllerCommand::paste);
        view.setDelete(controllerCommand::delete);
        view.setSelectAll(controllerChart::selectAll);
        view.setFind(controllerChart::find);
        view.setFindNext(controllerChart::findNext);
        view.setFindPrevious(controllerChart::findPrevious);
        view.setNudge(controllerChart::nudge);
        view.setGrid(controllerChart::gridSettings);
        view.setPreferences(controllerCommand::preferences);

        view.setFit(controllerChart::fit);
        view.setCenter(controllerChart::center);
        view.setJump(controllerChart::jump);
        view.setReset(controllerChart::reset);
        view.setShowPageBreaks(controllerChart::toggleShowPageBreaks);

        view.setHelp(controllerCommand::help);
        view.setAbout(controllerCommand::about);
    }
}
