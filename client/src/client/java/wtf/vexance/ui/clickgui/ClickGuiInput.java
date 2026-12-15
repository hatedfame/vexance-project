package wtf.vexance.ui.clickgui;

import java.util.List;
import java.util.Locale;
import wtf.vexance.config.EspConfig;
import wtf.vexance.config.HudConfig;
import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.StevePreview;
import wtf.vexance.render.Theme;
import wtf.vexance.render.cosmetica.Cosmetica;
import wtf.vexance.render.fonts.Fonts;
import wtf.vexance.render.hud.media.SoundCloud;
import wtf.vexance.render.hud.media.TrackLibrary;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import wtf.vexance.ui.clickgui.elements.SliderElement;
import wtf.vexance.ui.clickgui.elements.BlockPickerElement;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ClickGuiInput {
    private final ClickGuiModernScreen gui;

    public ClickGuiInput(ClickGuiModernScreen gui) {
        this.gui = gui;
    }

    public boolean clickRegion(ClickGuiRegion region, double mouseX, double mouseY) {
        playClickSound(region);

        switch (region.type) {
            case preview -> {
                return StevePreview.press((float) mouseX, (float) mouseY);
            }
            case railnav -> {
                int index = (Integer) region.data;

                if (gui.page != pageModules) {
                    gui.page = pageModules;
                    gui.itemAnim = 1.0F;
                    gui.crumbAnim = 1.0F;
                    gui.pageDir = 1.0F;
                }

                if (gui.activeCategory != index) {
                    gui.pageDir = index > gui.activeCategory ? 1.0F : -1.0F;
                    gui.activeCategory = index;
                    gui.itemAnim = 1.0F;
                    gui.crumbAnim = 1.0F;
                    gui.textField.unfocus();
                }

                return true;
            }
            case topbtn -> {
                int button = (Integer) region.data;
                int target = button == 0 ? pageSettings : button == 2 ? pageConfigs
                    : button == 3 ? pageTracks : pageCosmetics;
                int slot = target == pageSettings ? 2 : target == pageConfigs ? 3
                    : target == pageTracks ? 1 : 4;

                if (button == 0) {
                    gui.settingsTab = settingsRoot;
                }

                if (gui.page != target) {
                    gui.pageDir = target > gui.page ? 1.0F : -1.0F;
                    gui.page = target;
                    gui.itemAnim = 1.0F;
                    gui.crumbAnim = 1.0F;
                    gui.textField.unfocus();
                    gui.scrollTargets[slot] = 0.0F;
                }

                return true;
            }
            case search -> {
                gui.focusType = focusSearch;
                return true;
            }
            case trksearch -> {
                gui.focusType = focusTrack;
                return true;
            }
            case trkchip -> {
                if ((Integer) region.data == 0) {
                    TrackLibrary.setRepeat(!TrackLibrary.repeat());
                } else {
                    TrackLibrary.setShuffle(!TrackLibrary.shuffle());
                }

                gui.textField.unfocus();
                return true;
            }
            case trkctrl -> {
                int button = (Integer) region.data;

                if (button != 1 && TrackLibrary.current() == null) {
                    return true;
                }

                if (button == 0) {
                    TrackLibrary.previous();
                } else if (button == 1) {
                    TrackLibrary.togglePause();
                } else {
                    TrackLibrary.next();
                }

                gui.textField.unfocus();
                return true;
            }
            case trkrow -> {
                SoundCloud.Track track = (SoundCloud.Track) region.owner;
                List<SoundCloud.Track> context = gui.trackResults.contains(track)
                    ? gui.trackResults : TrackLibrary.favorites();
                gui.textField.unfocus();

                if (mouseX >= region.x + region.width - 26.0F * size) {
                    TrackLibrary.toggleFavorite(track);
                } else {
                    TrackLibrary.play(track, context);
                }

                return true;
            }
            case cosmsearch -> {
                gui.focusType = focusCosmetic;
                return true;
            }
            case cosmchip -> {
                gui.cosmeticType = Cosmetica.attachments[(Integer) region.data];
                gui.textField.unfocus();
                gui.cosmeticsLayout.runCosmeticSearch();
                return true;
            }
            case cosmrow -> {
                Cosmetica.Cosmetic cosmetic = (Cosmetica.Cosmetic) region.owner;
                gui.textField.unfocus();

                if (mouseX >= region.x + region.width - 26.0F * size
                    && !Cosmetica.worn(cosmetic.id())) {
                    Cosmetica.delete(cosmetic.id());
                    gui.cosmeticResults = List.of();
                } else {
                    gui.cosmeticsLayout.toggleWear(cosmetic);
                }

                return true;
            }
            case card -> {
                Module module = (Module) region.owner;

                if (module.expand > 0.5F && mouseY > region.y + cardH * size) {
                    return false;
                }

                module.enabled = !module.enabled;
                VexanceSounds.moduleToggle(module.enabled);
                return true;
            }
            case gear -> {
                Module module = (Module) region.owner;
                boolean wasExpanded = module.expanded;
                module.expanded = !wasExpanded;
                gui.textField.unfocus();
                gui.bindingModule = null;
                return true;
            }
            case bindchip -> {
                Module module = (Module) region.owner;
                gui.bindingModule = gui.bindingModule == module ? null : module;
                gui.textField.unfocus();
                return true;
            }
            case checkrow -> {
                Module module = (Module) region.owner;
                module.enabled = !module.enabled;
                VexanceSounds.moduleToggle(module.enabled);
                return true;
            }
            case setrow -> {
                Setting setting = (Setting) region.owner;
                return setRowClick(region, setting, mouseX, mouseY);
            }
            case esptarget -> {
                EspConfig.toggleTarget((String) region.data);
                return true;
            }
            case modechip -> {
                Setting setting = (Setting) region.owner;
                String option = (String) region.data;

                if (setting.single) {
                    setting.selected.clear();
                    setting.selected.add(option);
                } else if (setting.selected.contains(option)) {
                    setting.selected.remove(option);
                } else {
                    setting.selected.add(option);
                }

                if (setting.soundPicker) {
                    VexanceSounds.preview(option);
                }

                return true;
            }
            case themchip -> {
                Theme.select((Integer) region.data);
                Theme.draftActive = false;
                return true;
            }
            case themerandom -> {
                Theme.randomDraft();
                gui.themeGui.refreshDraftSettings();
                return true;
            }
            case themename -> {
                gui.focusType = focusThemeName;
                return true;
            }
            case themesave -> {
                gui.themeGui.saveDraft();
                return true;
            }
            case themdelete -> {
                gui.themeGui.deleteSelected();
                return true;
            }
            case styleseg -> {
                if ((Integer) region.data == 1) {
                    gui.switchToOld();
                } else {
                    HudConfig.guiStyle = 1;
                }

                return true;
            }
            case blurcard -> {
                HudConfig.blurShader = (Integer) region.data;
                return true;
            }
            case fontcard -> {
                Fonts.select(Fonts.choices[(Integer) region.data].id());
                return true;
            }
            case setshelf -> {
                gui.settingsTab = (Integer) region.data + 1;
                gui.itemAnim = 1.0F;
                gui.pageDir = 1.0F;
                gui.scrollTargets[2] = 0.0F;
                gui.scrolls[2] = 0.0F;
                return true;
            }
            case setback -> {
                gui.settingsTab = settingsRoot;
                gui.itemAnim = 1.0F;
                gui.pageDir = -1.0F;
                gui.scrollTargets[2] = 0.0F;
                gui.scrolls[2] = 0.0F;
                return true;
            }
            case hudcard -> {
                HudConfig.hudStyle = (Integer) region.data;
                return true;
            }
            case hudpreview -> {
                return true;
            }
            case bslider -> {
                gui.heldBlur = region;
                SliderElement.applyBlurSlider(region, mouseX);
                return true;
            }
            case cfgchip -> {
                if (!gui.configsBusy) {
                    gui.configsLayout.runConfigAction((Integer) region.data);
                }

                return true;
            }
            case importbox -> {
                gui.focusType = focusImport;
                gui.configsStatus = "";
                return true;
            }
            case activate -> {
                gui.configsLayout.runImport();
                return true;
            }
            case namebox -> {
                gui.focusType = focusName;
                gui.configsStatus = "";
                return true;
            }
            case cfgrow -> {
                gui.configsSelected = (CloudConfigEntry) region.owner;
                gui.configsStatus = "";
                return true;
            }
            case sharebg -> {
                gui.shareDialog = false;
                return true;
            }
            case shareact -> {
                int action = (Integer) region.data;

                if (action == 0) {
                    gui.configsLayout.runShare(true);
                } else if (action == 1) {
                    gui.configsLayout.runShare(false);
                } else {
                    gui.shareDialog = false;
                }

                return true;
            }
            case pickersv -> {
                gui.heldPickerSv = region;
                gui.colorPicker.applyPickerSv(region, mouseX, mouseY);
                return true;
            }
            case pickerhue -> {
                gui.heldPickerHue = region;
                gui.colorPicker.applyPickerHue(region, mouseX);
                return true;
            }
            case pickerpreset -> {
                if (gui.pickerSetting != null) {
                    gui.pickerSetting.color = colorPresets[(Integer) region.data];
                    gui.colorPicker.syncPicker();
                }

                return true;
            }
            case pickerhex -> {
                if (gui.pickerSetting != null) {
                    gui.focusType = focusHex;
                    gui.focusSetting = gui.pickerSetting;
                    gui.hexBuffer = String.format(Locale.ROOT, "%06X", gui.pickerSetting.color & 0xFFFFFF);
                }

                return true;
            }
            case pickercopy -> {
                gui.colorPicker.copyHex();
                return true;
            }
            case pickerbox -> {
                gui.textField.unfocus();
                return true;
            }
            case pickerclose, pickerbg -> {
                gui.colorPicker.closePicker();
                return true;
            }
            case blockbg, blockclose, blockdone -> {
                gui.blockPicker.closePicker();
                return true;
            }
            case blockbox -> {
                gui.textField.unfocus();
                return true;
            }
            case blocksearch -> {
                gui.focusType = focusBlockSearch;
                return true;
            }
            case blockclear -> {
                gui.blockPicker.clearQuery();
                gui.focusType = focusBlockSearch;
                return true;
            }
            case blockrow -> {
                BlockPickerElement.BlockEntry entry =
                    (BlockPickerElement.BlockEntry) region.owner;
                gui.blockPicker.toggle(entry.id());
                return true;
            }
            default -> {
            }
        }

        return false;
    }

    private void playClickSound(ClickGuiRegion region) {
        switch (region.type) {
            case railnav, topbtn, setshelf, setback, styleseg, blurcard, fontcard, hudcard,
                trkchip, cosmchip, cfgchip -> VexanceSounds.guiSwitch();
            case bindchip -> VexanceSounds.guiBind();
            case bslider -> VexanceSounds.guiSlider();
            case card -> {
            }
            case setrow -> playSettingSound((Setting) region.owner);
            default -> VexanceSounds.guiClick();
        }
    }

    private void playSettingSound(Setting setting) {
        if (setting.type == Setting.Type.SLIDER || setting.type == Setting.Type.RANGE) {
            VexanceSounds.guiSlider();
        } else if (setting.type == Setting.Type.BIND) {
            VexanceSounds.guiBind();
        } else {
            VexanceSounds.guiClick();
        }
    }

    public boolean setRowClick(ClickGuiRegion region, Setting setting, double mouseX, double mouseY) {
        switch (setting.type) {
            case SLIDER -> {
                gui.heldSlider = region;
                SliderElement.applySettingSlider(region, mouseX);
                return true;
            }
            case RANGE -> {
                gui.heldSlider = region;
                gui.heldRangeHigh = SliderElement.isHighRangeHandle(region, mouseX);
                SliderElement.applySettingRange(region, mouseX, gui.heldRangeHigh);
                return true;
            }
            case CHECK -> {
                setting.checked = !setting.checked;
                return true;
            }
            case TEXT -> {
                if (setting.blockPicker) {
                    gui.blockPicker.openPicker(setting);
                } else {
                    gui.focusType = focusText;
                    gui.focusSetting = setting;
                }

                return true;
            }
            case COLOR -> {
                gui.colorPicker.openPicker(setting);
                return true;
            }
            case BIND -> {
                gui.bindingSetting = setting;
                gui.bindingModule = null;
                gui.textField.unfocus();
                return true;
            }
            default -> {
            }
        }

        return true;
    }
}
