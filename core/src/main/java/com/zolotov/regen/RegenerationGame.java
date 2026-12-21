/*
 * Copyright (c) 2026 Vladimir Zolotov
 *
 * Этот файл является частью проекта Regeneration.
 * Разрешён просмотр в образовательных целях.
 * Запрещено: коммерческое использование, распространение, модификация.
 * Лицензия: https://github.com/ZYOZI/regeneration-game/blob/master/LICENSE
 */

package com.zolotov.regen;

import com.badlogic.gdx.Game;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class RegenerationGame extends Game {

    @Override
    public void create() {
        setScreen(new WorldScreen(this));   // Cоздаём первый экран
    }

    @Override
    public void render() {
        super.render();     // Делегируем рендер активному экрану
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {      // Освобождаем ресурсы текущего экрана
            getScreen().dispose();
        }
    }
}
