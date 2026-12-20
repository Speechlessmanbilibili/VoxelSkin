// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package com.terraformersmc.modmenu.api;

/**
 * 零外部 Maven 依赖的 ModMenu 编译期最小桩接口，运行时由真实 ModMenu 提供。
 */
public interface ModMenuApi {
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }
}
