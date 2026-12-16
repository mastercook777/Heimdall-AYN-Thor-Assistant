package com.mastercook777.heimdall;

/** Derives editable preview colors while preserving the inherited material geometry. */
final class CustomThemeColors {
    private static final double MIN_CONTRAST = 3.1;

    private CustomThemeColors() {
    }

    static final class Result {
        final ResolvedTheme theme;
        final double minimumContrast;

        Result(ResolvedTheme theme, double minimumContrast) {
            this.theme = theme;
            this.minimumContrast = minimumContrast;
        }
    }

    static int surfaceColor(ResolvedTheme base) {
        if (base.family() == ThemeFamily.FREYA) {
            ThemeCncColors.Surface surface = base.cncColors.surface(ThemeCncColors.RAISED);
            return mix(surface.faceTop, surface.faceBottom, 128);
        }
        ThemeGlassColors.Surface surface =
                base.glassColors.surface(ThemeGlassColors.MACRO_SECONDARY);
        int page = opaqueOver(base.palette.pageBackground, 0xFF000000);
        return mix(opaqueOver(surface.top, page), opaqueOver(surface.bottom, page), 128);
    }

    static int linkedTouchSurfaceColor(ResolvedTheme base, CustomThemeStore.Recipe recipe) {
        ThemeComponentColors colors = base.componentColors;
        int surface = surfaceColor(base);
        int target = surfaceTarget(base, surface, recipe.surface);
        int backdrop = touchBackdrop(base, pageColor(base, recipe.background), recipe.border);
        return mix(opaqueOver(shift(colors.inputFaceIdleTop, surface, target), backdrop),
                opaqueOver(shift(colors.inputFaceIdleBottom, surface, target), backdrop), 128);
    }

    private static int pageColor(ResolvedTheme base, Integer pageSeed) {
        if (pageSeed == null) {
            return opaqueOver(base.palette.pageBackground, 0xFF000000);
        }
        boolean light = base.family() == ThemeFamily.FREYA;
        return mix(light ? 0xFFFFFFFF : 0xFF000000, pageSeed, light ? 53 : 72);
    }

    private static int touchBackdrop(ResolvedTheme base, int page, Integer borderSeed) {
        if (base.family() != ThemeFamily.FREYA) {
            return page;
        }
        ThemeCncColors.TouchBorder border = base.cncColors.touchBorder;
        int shell = opaqueOver(toneBorder(border.shell[1], borderSeed, 132), page);
        int rim = opaqueOver(toneBorder(border.rim[1], borderSeed, 90), shell);
        return opaqueOver(toneBorder(border.separator[1], borderSeed, 174), rim);
    }

    private static int surfaceTarget(ResolvedTheme base, int surface, Integer surfaceSeed) {
        boolean light = base.family() == ThemeFamily.FREYA;
        return surfaceSeed == null ? surface
                : mix(light ? 0xFFFFFFFF : 0xFF000000, surfaceSeed, light ? 68 : 86);
    }

    static Result generate(ResolvedTheme base, CustomThemeStore.Recipe recipe) {
        Integer pageSeed = recipe.background;
        Integer surfaceSeed = recipe.surface;
        Integer accentSeed = recipe.accent;
        Integer borderSeed = recipe.border;
        Integer textSeed = recipe.text;
        ThemePalette p = base.palette;
        ThemeComponentColors c = base.componentColors;
        boolean light = base.family() == ThemeFamily.FREYA;
        int neutral = light ? 0xFFFFFFFF : 0xFF000000;
        int page = pageColor(base, pageSeed);
        int surface = surfaceColor(base);
        int target = surfaceTarget(base, surface, surfaceSeed);
        Integer touchSeed = recipe.touchSurface;
        int faceSource = touchSeed == null ? surface
                : mix(c.inputFaceIdleTop, c.inputFaceIdleBottom, 128);
        int faceTarget = touchSeed == null ? target : mix(neutral, touchSeed, light ? 96 : 115);
        int faceTop = shift(c.inputFaceIdleTop, faceSource, faceTarget);
        int faceBottom = shift(c.inputFaceIdleBottom, faceSource, faceTarget);
        int activeFaceTop = shift(c.inputFaceActiveTop, faceSource, faceTarget);
        int activeFaceBottom = shift(c.inputFaceActiveBottom, faceSource, faceTarget);
        int backdrop = touchBackdrop(base, page, borderSeed);
        int[] touchFaces = {opaqueOver(faceTop, backdrop), opaqueOver(faceBottom, backdrop),
                opaqueOver(activeFaceTop, backdrop), opaqueOver(activeFaceBottom, backdrop)};
        Integer linkedInputAccent = accentSeed != null || touchSeed != null || surfaceSeed != null
                ? readableAccent(accentSeed == null ? p.activeInput : accentSeed, touchFaces) : null;
        ThemeGlassColors glass = base.glassColors;
        ThemeCncColors cnc = base.cncColors;
        if (light && (surfaceSeed != null || accentSeed != null || borderSeed != null)) {
            cnc = tintCnc(cnc, surface, target, accentSeed, borderSeed);
        }
        if (!light && (linkedInputAccent != null || borderSeed != null)) {
            glass = tintGlass(glass, surface, target, accentSeed, borderSeed, linkedInputAccent);
        }
        int[] dock;
        int[] macro;
        int[] input;
        if (light) {
            dock = cncSamples(cnc.surface(ThemeCncColors.FLUSH), page);
            macro = cncSamples(cnc.surface(ThemeCncColors.RAISED), page);
            input = cncSamples(cnc.surface(ThemeCncColors.INPUT_FRAME), page);
        } else {
            ThemeGlassColors.Surface chrome = glass.surface(ThemeGlassColors.SYSTEM_CHROME);
            ThemeGlassColors.Surface idleMacro = glass.surface(ThemeGlassColors.MACRO_SECONDARY);
            dock = samples(chrome.top, chrome.bottom, page);
            macro = samples(idleMacro.top, idleMacro.bottom, page);
            input = samples(faceTop, faceBottom, page);
        }
        boolean customSurface = pageSeed != null || surfaceSeed != null;
        boolean adjustPalette = customSurface || accentSeed != null;
        if (!adjustPalette && borderSeed == null && textSeed == null && touchSeed == null) {
            double minimum = Math.min(minimumContrast(c.dockIconSelected, dock),
                    Math.min(minimumContrast(p.accent, macro), minimumContrast(p.activeInput, input)));
            return new Result(base, minimum);
        }
        int dockAccent = adjustPalette
                ? readable(accentSeed == null ? c.dockIconSelected : accentSeed, light, dock, MIN_CONTRAST)
                : c.dockIconSelected;
        int macroAccent = adjustPalette
                ? readable(accentSeed == null ? p.accent : accentSeed, light, macro, MIN_CONTRAST) : p.accent;
        int inputAccent = adjustPalette
                ? readable(accentSeed == null ? p.activeInput : accentSeed, light, input, MIN_CONTRAST)
                : p.activeInput;
        if (linkedInputAccent != null) {
            inputAccent = linkedInputAccent;
            input = touchFaces;
        }
        int settingsFill = light ? cnc.menuPanelFill : glass.surface(ThemeGlassColors.SETTINGS_CONTENT).top;
        int controlFill = light ? cnc.menuFill : glass.surface(ThemeGlassColors.CONTROL).top;
        int selectedFill = light ? cnc.menuSelectedFill : glass.surface(ThemeGlassColors.SELECTED_CONTROL).top;
        int[] textSurfaces = {page, dock[0], dock[1], dock[2], macro[0], macro[1], macro[2],
                opaqueOver(settingsFill, page), opaqueOver(controlFill, page), opaqueOver(selectedFill, page)};
        int primary = adjustPalette || textSeed != null
                ? readable(textSeed == null ? p.textPrimary : textSeed, light, textSurfaces, 4.5)
                : p.textPrimary;
        int secondary = adjustPalette || textSeed != null
                ? readable(textSeed == null ? p.textSecondary : mix(textSeed, neutral, 56),
                        light, textSurfaces, 4.5)
                : p.textSecondary;
        Integer neutralIcon = textSeed == null ? null : secondary;
        int dockIdle = customSurface || neutralIcon != null
                ? readable(tint(c.dockIconIdle, neutralIcon), light, dock, MIN_CONTRAST) : c.dockIconIdle;
        int macroIcon = customSurface || neutralIcon != null
                ? readable(tint(c.macroIconDefault, neutralIcon), light, macro, MIN_CONTRAST) : c.macroIconDefault;
        ThemePalette palette = new ThemePalette(page, pageSeed == null ? p.flatPageBackground : page,
                shift(p.surfaceBase, surface, target), shift(p.surfaceRaised, surface, target),
                shift(p.surfaceInset, surface, target), shift(p.surfaceControl, surface, target),
                shift(p.surfaceField, surface, target),
                primary, secondary, p.textDisabled,
                toneBorder(p.edgeNeutral, borderSeed, 180), toneBorder(p.edgeStrong, borderSeed, 194),
                macroAccent, adjustPalette ? macroAccent : p.accentStrong,
                adjustPalette ? withAlpha(macroAccent, p.accentEdge) : p.accentEdge,
                adjustPalette ? macroAccent : p.accentGradientEnd,
                adjustPalette ? macroAccent : p.focus, adjustPalette ? dockAccent : p.selection,
                inputAccent, p.quickActionDivider, p.volumeTrack,
                accentSeed == null ? p.volumeActive : macroAccent, toneBorder(p.inputEdgeIdle, borderSeed, 175),
                adjustPalette || linkedInputAccent != null ? withAlpha(inputAccent, p.inputEdgeActive) : p.inputEdgeActive,
                p.inputGlowIdle, adjustPalette || linkedInputAccent != null
                        ? withAlpha(inputAccent, p.inputGlowActive) : p.inputGlowActive,
                p.inputTexture,
                p.inputTextureAlt, tint(p.inputCenter, linkedInputAccent));
        int hardwareAccent = recipe.matchAccentLighting
                ? ThemeJoystickLighting.matchAccentColor(base.hardwareAccent, accentSeed)
                : base.hardwareAccent;
        ThemeDefinition definition = new ThemeDefinition(base.id(), new String[0], base.family(),
                hardwareAccent, palette, tintComponents(c, adjustPalette ? dockAccent : c.dockIndicator,
                        dockAccent, dockIdle, macroIcon, faceTop, faceBottom, activeFaceTop, activeFaceBottom,
                        surface, target, linkedInputAccent, accentSeed == null ? null : macroAccent,
                        borderSeed, neutralIcon),
                base.semanticStates, base.materials, glass, cnc, base.definition.displayNameRes);
        double minimum = Math.min(minimumContrast(dockAccent, dock),
                Math.min(minimumContrast(macroAccent, macro), minimumContrast(inputAccent, input)));
        return new Result(new ResolvedTheme(definition), minimum);
    }

    private static ThemeGlassColors tintGlass(ThemeGlassColors c, int original, int target,
            Integer accentSeed, Integer borderSeed, Integer inputAccent) {
        ThemeGlassColors.Surface[] surfaces =
                new ThemeGlassColors.Surface[ThemeGlassColors.SETTINGS_CONTENT + 1];
        for (int role = 0; role < surfaces.length; role++) {
            ThemeGlassColors.Surface s = c.surface(role);
            if (original == target && accentSeed == null && borderSeed == null) {
                surfaces[role] = s;
                continue;
            }
            if (role == ThemeGlassColors.MEDIA_FRAME || role == ThemeGlassColors.MAGNIFIER_FRAME
                    || role == ThemeGlassColors.FULLSCREEN_CHROME || role == ThemeGlassColors.FULLSCREEN_CONTROL
                    || role == ThemeGlassColors.FULLSCREEN_REVEAL || role == ThemeGlassColors.KEYBOARD_FRAME
                    || role == ThemeGlassColors.FULL_KEYBOARD_FRAME || role == ThemeGlassColors.KEYBOARD_TOOLBAR) {
                surfaces[role] = s;
                continue;
            }
            int top = shift(s.top, original, target);
            int bottom = shift(s.bottom, original, target);
            int edgeTop = s.edgeTop;
            int edgeBottom = s.edgeBottom;
            if (accentSeed != null && selectedGlassRole(role)) {
                int accent = readable(accentSeed, false, samples(top, bottom, 0xFF000000), MIN_CONTRAST);
                top = withAlpha(mix(top, accent, 22), top);
                bottom = withAlpha(mix(bottom, accent, 17), bottom);
                edgeTop = withAlpha(accent, edgeTop);
                edgeBottom = withAlpha(accent, edgeBottom);
            } else if (!selectedGlassRole(role)) {
                edgeTop = toneBorder(edgeTop, borderSeed, 179);
                edgeBottom = toneBorder(edgeBottom, borderSeed, 162);
            }
            surfaces[role] = new ThemeGlassColors.Surface(top, bottom, edgeTop, edgeBottom);
        }
        Integer capAccent = inputAccent == null ? null
                : readableAccent(inputAccent, c.rightStickCap);
        return new ThemeGlassColors(surfaces, c.rightStickWell, c.rightStickWellEdge,
                c.rightStickDeadZone, c.rightStickTrailIdle, c.rightStickCap, c.rightStickCapIdleEdge,
                tint(c.rightStickCapActiveEdge, capAccent), c.virtualMouseStrip,
                toneBorder(c.virtualMouseStripEdge, borderSeed, 175),
                toneBorder(c.virtualMouseDivider, borderSeed, 155),
                toneBorderStops(c.virtualMousePressed, inputAccent, 255));
    }

    private static boolean selectedGlassRole(int role) {
        switch (role) {
            case ThemeGlassColors.SELECTED_CONTROL:
            case ThemeGlassColors.SECTION_SELECTED:
            case ThemeGlassColors.PRIMARY_ACTION:
            case ThemeGlassColors.MACRO_FOCUSED:
            case ThemeGlassColors.PROFILE_LIST_SELECTED:
            case ThemeGlassColors.MAP_SELECTED:
            case ThemeGlassColors.MACRO_ICON_SELECTED:
            case ThemeGlassColors.SELECTED_BADGE:
            case ThemeGlassColors.SETTINGS_SECTION_SELECTED:
                return true;
            default:
                return false;
        }
    }

    private static ThemeCncColors tintCnc(ThemeCncColors c, int original, int target,
            Integer accentSeed, Integer borderSeed) {
        int selected = shift(c.menuSelectedFill, original, target);
        if (accentSeed != null) {
            selected = withAlpha(mix(selected, accentSeed, 32), selected);
        }
        ThemeCncColors.TouchBorder touch = c.touchBorder;
        if (borderSeed != null) {
            touch = new ThemeCncColors.TouchBorder(toneBorderStops(touch.shell, borderSeed, 132),
                    toneBorderStops(touch.rim, borderSeed, 90),
                    toneBorderStops(touch.separator, borderSeed, 174));
        }
        return new ThemeCncColors(tintCncFace(c.surface(ThemeCncColors.FLUSH), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.RAISED), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.INSET), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.CONTROL), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.SHALLOW_INSET), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.FIELD), original, target, borderSeed),
                tintCncFace(c.surface(ThemeCncColors.INPUT_FRAME), original, target, borderSeed),
                shift(c.menuFill, original, target), selected, shift(c.menuMutedFill, original, target),
                toneBorder(c.menuEdge, borderSeed, 188), toneBorder(c.menuMutedEdge, borderSeed, 150),
                shift(c.menuPanelFill, original, target),
                c.fullscreenToolbarTop, c.fullscreenToolbarBottom,
                c.fullscreenToolbarEdgeTop, c.fullscreenToolbarEdgeBottom, touch);
    }

    private static ThemeCncColors.Surface tintCncFace(ThemeCncColors.Surface s, int original, int target,
            Integer borderSeed) {
        return new ThemeCncColors.Surface(shift(s.roleColor, original, target),
                shift(s.faceTop, original, target), shift(s.faceBottom, original, target),
                shift(s.mutedFaceTop, original, target), shift(s.mutedFaceBottom, original, target),
                toneBorderStops(s.shellColors(), borderSeed, 132),
                toneBorderStops(s.rimColors(), borderSeed, 90), toneBorder(s.keyline, borderSeed, 174));
    }

    private static int[] toneBorderStops(int[] stops, Integer seed, int strength) {
        if (seed == null) {
            return stops;
        }
        int[] result = new int[stops.length];
        for (int i = 0; i < stops.length; i++) {
            result[i] = toneBorder(stops[i], seed, strength);
        }
        return result;
    }

    private static int toneBorder(int original, Integer seed, int strength) {
        return seed == null ? original : withAlpha(mix(original, seed, strength), original);
    }

    private static int shift(int layer, int original, int target) {
        int red = shiftChannel(layer >> 16, original >> 16, target >> 16);
        int green = shiftChannel(layer >> 8, original >> 8, target >> 8);
        int blue = shiftChannel(layer, original, target);
        return (layer & 0xFF000000) | red << 16 | green << 8 | blue;
    }

    private static int shiftChannel(int layer, int original, int target) {
        int value = (layer & 255) - (original & 255) + (target & 255);
        return Math.max(0, Math.min(255, value));
    }

    private static ThemeComponentColors tintComponents(ThemeComponentColors c, int dockIndicator, int dockAccent,
            int dockIdle, int macroIcon, int faceTop, int faceBottom, int activeFaceTop, int activeFaceBottom,
            int originalSurface, int surface, Integer inputAccent, Integer accent, Integer borderSeed,
            Integer neutralIcon) {
        int[] gridPreview = new int[ThemeComponentColors.GRID_OTHER + 1];
        int[] gridSelected = new int[gridPreview.length];
        for (int slot = 0; slot < gridPreview.length; slot++) {
            gridPreview[slot] = c.gridPreview(slot);
            gridSelected[slot] = c.gridSelected(slot);
        }
        return new ThemeComponentColors(dockIndicator, dockAccent, dockIdle,
                c.dockSettingsDivider, shift(c.flatSurfaceFill, originalSurface, surface),
                toneBorder(c.flatSurfaceEdge, borderSeed, 180), c.navTransparentTop,
                c.navTransparentBottom, toneBorder(c.structuralDivider, borderSeed, 155),
                toneBorder(c.structuralDividerSubtle, borderSeed, 105),
                c.gridDraftShield, c.gridDraftWarning, tint(c.quickVolumeIcon, neutralIcon),
                tint(c.quickVolumeThumbIdle, accent),
                tint(c.quickVolumeThumbPressed, accent == null ? null
                        : mix(accent, c.quickVolumeThumbHighlight, 44)),
                c.quickVolumeThumbEdge, c.quickVolumeThumbHighlight,
                tint(c.quickActionIconIdle, neutralIcon), c.quickActionMagnifierStop, c.macroIconFocused,
                tint(c.macroIconUtility, neutralIcon), macroIcon, c.fullscreenBackground,
                c.selectedCheckIcon, c.disabledControlAlpha, c.mediaPreviewBackground,
                c.overlayScrim, tint(c.precisionReticleOuterIdle, inputAccent),
                tint(c.precisionReticleOuterActive, inputAccent), tint(c.precisionReticleInnerIdle, inputAccent),
                tint(c.precisionReticleInnerActive, inputAccent), tint(c.precisionReticleCenter, inputAccent),
                c.inputDepthIdleCenter, c.inputDepthActiveCenter, c.inputDepthOuter,
                faceTop, faceBottom, activeFaceTop, activeFaceBottom, tint(c.inputFocusCornerIdle, inputAccent),
                tint(c.inputFocusCornerActive, inputAccent),
                tint(c.touchPointHalo, inputAccent), tint(c.touchPointCore, inputAccent),
                tint(c.inputCenterHalo, inputAccent), tint(c.inputCenterRing, inputAccent),
                tint(c.inputCenterAccentRing, inputAccent), tint(c.canvasPressedEdge, accent),
                tint(c.macroPressedOuter, accent), tint(c.macroPressedInner, accent),
                c.controlUnchecked, c.sliderTrack, c.mediaHintText, c.profileFallbackText,
                c.capturePrimary, c.captureControlFill, c.captureControlEdge, c.captureSecondaryFill,
                c.captureSecondaryEdge, c.batteryShell, c.batteryFill, c.batteryChargingBolt,
                c.statusLampOuter, c.statusLampSuccess, c.statusLampError, c.keyboard,
                c.gridLine, c.gridOuterBoundary, c.gridItemBoundary, c.gridResizeHandle,
                c.gridResizeGlyph, gridPreview, gridSelected);
    }

    private static int[] cncSamples(ThemeCncColors.Surface surface, int page) {
        return samples(surface.faceTop, surface.faceBottom, page);
    }

    private static int[] samples(int top, int bottom, int page) {
        int upper = opaqueOver(top, page);
        int lower = opaqueOver(bottom, page);
        return new int[]{upper, mix(upper, lower, 128), lower};
    }

    static int readableAccent(int seed, int... backgrounds) {
        boolean favorDark = minimumContrast(0xFF000000, backgrounds)
                >= minimumContrast(0xFFFFFFFF, backgrounds);
        return readable(seed, favorDark, backgrounds, MIN_CONTRAST);
    }

    private static int readable(int seed, boolean lightBackdrop, int[] backgrounds, double required) {
        seed |= 0xFF000000;
        if (minimumContrast(seed, backgrounds) >= required) {
            return seed;
        }
        int endpoint = lightBackdrop ? 0xFF000000 : 0xFFFFFFFF;
        int low = 1;
        int high = 255;
        while (low < high) {
            int middle = (low + high) / 2;
            if (minimumContrast(mix(seed, endpoint, middle), backgrounds) >= required) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        return mix(seed, endpoint, low);
    }

    private static double minimumContrast(int foreground, int[] backgrounds) {
        double luminance = luminance(foreground);
        double minimum = Double.POSITIVE_INFINITY;
        for (int background : backgrounds) {
            double other = luminance(background);
            minimum = Math.min(minimum,
                    (Math.max(luminance, other) + 0.05) / (Math.min(luminance, other) + 0.05));
        }
        return minimum;
    }

    private static double luminance(int rgb) {
        return 0.2126 * linearChannel(rgb >> 16) + 0.7152 * linearChannel(rgb >> 8)
                + 0.0722 * linearChannel(rgb);
    }

    private static double linearChannel(int channel) {
        double value = (channel & 0xFF) / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static int opaqueOver(int foreground, int background) {
        return mix(background, foreground, foreground >>> 24);
    }

    private static int mix(int from, int to, int amount) {
        int red = mixChannel(from >> 16, to >> 16, amount);
        int green = mixChannel(from >> 8, to >> 8, amount);
        int blue = mixChannel(from, to, amount);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static int mixChannel(int from, int to, int amount) {
        return ((from & 0xFF) * (255 - amount) + (to & 0xFF) * amount + 127) / 255;
    }

    private static int tint(int original, Integer rgb) {
        return rgb == null ? original : withAlpha(rgb, original);
    }

    private static int withAlpha(int rgb, int original) {
        return (rgb & 0x00FFFFFF) | (original & 0xFF000000);
    }
}
