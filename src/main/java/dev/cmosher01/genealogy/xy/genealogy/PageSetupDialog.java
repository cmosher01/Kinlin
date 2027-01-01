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

package dev.cmosher01.genealogy.xy.genealogy;

import com.itextpdf.kernel.geom.PageSize;
import dev.cmosher01.genealogy.xy.*;
import dev.cmosher01.pdf.PageSizes;
import lombok.*;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.*;

import static javax.swing.JOptionPane.*;

/*
page setup
    scale: %
    margin: pts
    tiled pages? (if no, then one-big-page w/ scale and margin)
        standard size:
            (menu) LETTER, etc.
            orientation: landscape, portrait
        custom size
            width: pts
            height: pts
        overlap: pts
        show layout guides?
*/



@RequiredArgsConstructor
public class PageSetupDialog {
    private static final @Nullable Object NO_SELECTION = null;

    private final @NonNull Window parent;
    private final @NonNull PageModel modelPage;

    public void dialog() {
        // scale
        val labScale = new JLabel("Scale:");
        val scale = new JTextField(s(modelPage.getScale()*100), 6);
        labScale.setLabelFor(scale);
        val unitsScale = new JLabel("%");

        // margin
        val labMargins = new JLabel("Margins:");
        val margins = new JTextField(s(modelPage.getM()), 6);
        labMargins.setLabelFor(margins);
        val unitsMargins = new JLabel("pts");

        // tiled
        val tiled = new JCheckBox("Tiled pages", this.modelPage.getOptPage().isPresent());

        // paper
        val labSize = new JLabel("Size:");
        val size = new JComboBox<>(PageSizes.names());
        val pageMatching = PageSizes.findMatch(this.modelPage.getOptPage());
        if (pageMatching.isPresent()) {
            size.setSelectedItem(PageSizes.mapPagesizeToName.get(pageMatching.get()));
        } else {
            size.setSelectedItem(NO_SELECTION);
        }

        // orient
        val orient = new ButtonGroup();
        val radPort = new JRadioButton("Portrait");
        radPort.setActionCommand("Portrait");
        orient.add(radPort);
        val radLand = new JRadioButton("Landscape");
        radLand.setActionCommand("Landscape");
        orient.add(radLand);
        val port = PageSizes.isPortrait(this.modelPage.getOptPage());
        orient.setSelected(radPort.getModel(), port);
        orient.setSelected(radLand.getModel(), !port);

        val panelOrient = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelOrient.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY), "Orientation"));
        panelOrient.add(radPort);
        panelOrient.add(radLand);

        // WxH
        // TODO allow user to enter custom page size

        // overlap
        val labOverlap = new JLabel("Overlap:");
        val overlap = new JTextField(s(modelPage.getV()), 6);
        labOverlap.setLabelFor(overlap);
        val unitsOverlap = new JLabel("pts");

        // guides
        val guides = new JCheckBox("Show layout guides", this.modelPage.isShowMarks());





        val form = new JPanel(new GridBagLayout());

        val c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridy = 0; c.gridx = 0;
            form.add(labScale, c);
            ++c.gridx;
            form.add(scale, c);
            ++c.gridx;
            form.add(unitsScale, c);

        ++c.gridy; c.gridx = 0;
            form.add(labMargins, c);
            ++c.gridx;
            form.add(margins, c);
            ++c.gridx;
            form.add(unitsMargins, c);

        ++c.gridy; c.gridx = 0;
            c.gridwidth = 2;
            form.add(tiled, c);
            c.gridwidth = 1;

        ++c.gridy; c.gridx = 0;
            form.add(labSize, c);
            ++c.gridx;
            form.add(size, c);

        ++c.gridy; c.gridx = 0;
            c.gridwidth = 2;
            form.add(panelOrient, c);
            c.gridwidth = 1;

        ++c.gridy; c.gridx = 0;
            form.add(labOverlap, c);
            ++c.gridx;
            form.add(overlap, c);
            ++c.gridx;
            form.add(unitsOverlap, c);

        ++c.gridy; c.gridx = 0;
            c.gridwidth = 2;
            form.add(guides, c);
            c.gridwidth = 1;



        final Runnable syncFieldState = () -> {
            labSize.setEnabled(tiled.isSelected());
            size.setEnabled(tiled.isSelected());
            panelOrient.setEnabled(tiled.isSelected());
            radPort.setEnabled(tiled.isSelected());
            radLand.setEnabled(tiled.isSelected());
            labOverlap.setEnabled(tiled.isSelected());
            overlap.setEnabled(tiled.isSelected());
            unitsOverlap.setEnabled(tiled.isSelected());
            guides.setEnabled(tiled.isSelected());
        };
        tiled.addItemListener(e -> syncFieldState.run());
        syncFieldState.run();





        boolean ask = true;

        while (ask) {
            val answer = showConfirmDialog(null, form, MenuView.CMD_PAGE_SETUP, JOptionPane.OK_CANCEL_OPTION);
            ask = false;
            if (answer == OK_OPTION) {
                try {
                    this.modelPage.setScale(parseScale(scale));
                    this.modelPage.setM(parseMargin(margins));
                    if (tiled.isSelected()) {
                        this.modelPage.setOptPage(parseSize(size, orient));
                    } else {
                        this.modelPage.setOptPage(Optional.empty());
                    }
                    this.modelPage.setV(parseOverlap(overlap));
                    this.modelPage.setShowMarks(guides.isSelected());
                } catch (final Exception ex) {
                    showErrorDialog(ex);
                    ask = true;
                }
            }
        }
    }



    private void showErrorDialog(final @NonNull Exception e) {
        showMessageDialog(this.parent, e.getMessage(), "Invalid Input", ERROR_MESSAGE);
    }





    private static double parseScale(final @NonNull JTextField scale) throws NumberFormatException {
        val r = Double.parseDouble(scale.getText().strip());
        if (r <= 0) {
            throw new NumberFormatException("Scale must be greater than zero.");
        }
        return r/100;
    }

    private static float parseMargin(final @NonNull JTextField margins) {
        val r = Float.parseFloat(margins.getText().strip());
        if (r < 0) {
            throw new NumberFormatException("Margin cannot be negative.");
        }
        return r;
    }

    private static @NonNull Optional<PageSize> parseSize(final @NonNull JComboBox<String> size, final @NonNull ButtonGroup orient) {
        var r = PageSizes.mapNameToPagesize.get(safe(size.getSelectedItem()));
        if (Objects.isNull(r)) {
            return Optional.empty();
        }
        if (orient.getSelection().getActionCommand().equals("Landscape")) {
            r = r.rotate();
        }
        return Optional.of(r);
    }

    private static float parseOverlap(JTextField overlap) {
        val r = Float.parseFloat(overlap.getText().strip());
        if (r < 0) {
            throw new NumberFormatException("Overlap cannot be negative.");
        }
        return r;
    }





    private static @NonNull String safe(final @Nullable Object objectOrNull) {
        if (Objects.isNull(objectOrNull)) {
            return "";
        }
        val s = objectOrNull.toString();
        if (Objects.isNull(s)) {
            return "";
        }
        return s.strip();
    }

    private static @NonNull String s(final double d) {
        return String.format("%.1f", d);
    }
}
