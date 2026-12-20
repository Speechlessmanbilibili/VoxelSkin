// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/**
 * 零外部 Maven 依赖的 ModMenu 编译期配置界面工厂最小桩接口，运行时由真实 ModMenu 提供。
 */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
