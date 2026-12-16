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
