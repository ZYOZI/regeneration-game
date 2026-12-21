/*
 * Copyright (c) 2026 Vladimir Zolotov
 *
 * Этот файл является частью проекта Regeneration.
 * Разрешён просмотр в образовательных целях.
 * Запрещено: коммерческое использование, распространение, модификация.
 * Лицензия: https://github.com/ZYOZI/regeneration-game/blob/master/LICENSE
 */

package com.zolotov.regen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;

public class WorldScreen implements Screen {
    private float idleTime = 0f;  // накопитель времени для синусоиды

    private final RegenerationGame game;
    private OrthographicCamera camera;
    private Texture playerTexture;
    private TextureRegion playerRegion;
    private SpriteBatch batch;
    private ShapeRenderer shadowRenderer;

    // Настройка карты
    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;

    // Параметры Рейзора
    private final float PLAYER_WIDTH = 36;
    private final float PLAYER_HEIGHT = 64;
    private final float PLAYER_SPEED = 60;    // пикселей в секунду

    //Границы мира
    private float worldWidth = 800;
    private float worldHeight = 800;

    // Позиция Рэйзора
    private float playerX = worldWidth/2 - PLAYER_WIDTH / 2f;
    private float playerY = worldHeight/2 - PLAYER_HEIGHT / 2f;

    // Границы камеры
    private final float cameraWidth = 500;
    private final float cameraHeight = 250;

    // "Тень. Бегство" — рывок на Shift
    private float dashTimer = 0;       // сколько длится рывок
    private float dashCooldown = 0;    // восстановление
    private final float DASH_DURATION = 0.2f;   // 0.2 сек
    private final float DASH_COOLDOWN = 1.0f;   // раз в секунду
    private final float DASH_MULTIPLIER = 3f;   // скорость x3

    public WorldScreen(RegenerationGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera = new OrthographicCamera();
        camera.setToOrtho(false, cameraWidth, cameraHeight);

        // Загружаем Tiled-карту
        map = new TmxMapLoader().load("maps/testMir1.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map);

        // Загружаем спрайт и ставим ЖЁСТКИЙ фильтр
        playerTexture = new Texture("razor.png");
        playerTexture.setFilter(
            Texture.TextureFilter.Nearest,   // magnification (увеличение)
            Texture.TextureFilter.Nearest    // minification  (уменьшение)
        );

        playerRegion = new TextureRegion(playerTexture);

        batch = new SpriteBatch();
        shadowRenderer = new ShapeRenderer();
    }

    private void updateCamera() {
        // Центр Рэйзора (камера следит за центром персонажа, а не за левым нижним углом)
        float targetX = playerX + PLAYER_WIDTH / 2f;
        float targetY = playerY + PLAYER_HEIGHT / 2f;

        // Размеры карты в пикселях
        float mapWidth = 1280f;
        float mapHeight = 960f;

        // Clamp: камера не выходит за границы карты
        // camera.viewportWidth/2 = 400, camera.viewportHeight/2 = 300
        float halfViewW = camera.viewportWidth / 2f;
        float halfViewH = camera.viewportHeight / 2f;

        camera.position.x = MathUtils.clamp(targetX, halfViewW, mapWidth - halfViewW);
        camera.position.y = MathUtils.clamp(targetY, halfViewH, mapHeight - halfViewH);

        camera.update();  // обязательно! без этого камера не перерисуется
    }

    @Override
    public void render(float delta) {
        // delta — время в секундах с прошлого кадра (≈ 0.016 при 60 FPS)
        // Это нужно для плавного движения независимо от FPS!

        // 1. Обработка ввода
        handleInput(delta);
        updateCamera();

        // 2. Инициализация карты
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);  // чёрный фон (на случай прозрачных тайлов)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Рисуем карту
        mapRenderer.setView(camera);  // привязываем камеру к карте
        mapRenderer.render();         // рендерим все слои


        // 3. Idle breathing: синусоида ±2 пикселя по Y
        idleTime += delta;
        float breathOffset = MathUtils.sinDeg(idleTime * 180f) * 2f;

        // 4. Рисуем Рэйзора (спрайт вместо квадратика)
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        // Тень. Бегство — Рэйзор становится фиолетовым (теневой!)
        if (dashTimer > 0) {
            batch.setColor(Color.PURPLE);   // умножаем цвет текстуры на фиолетовый
        } else {
            batch.setColor(Color.WHITE);    // обычный цвет, без тинта
        }

        // Определяем направление: если идём влево — зеркалим спрайт
        boolean facingLeft = (Gdx.input.isKeyPressed(Input.Keys.A) ||
            Gdx.input.isKeyPressed(Input.Keys.LEFT));

        batch.draw(
            playerRegion,
            playerX, playerY + breathOffset,    // x, y — позиция на экране
            0, 0,                // originX, originY — точка отражения (левый нижний угол)
            PLAYER_WIDTH, PLAYER_HEIGHT,  // width, height — размер спрайта
            facingLeft ? -1f : 1f,     // scaleX
            1f,                        // scaleY
            0                          // rotation
        );
        batch.end();

        // Тень под Рэйзором

        Gdx.gl.glEnable(GL20.GL_BLEND);  // ← ВКЛЮЧАЕМ alpha-blending!
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shadowRenderer.setProjectionMatrix(camera.combined);
        shadowRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shadowRenderer.setColor(0f, 0f, 0f, 0.3f);  // чёрный, 30% прозрачности

        // Овал тени: ширина = PLAYER_WIDTH * 0.8, высота = PLAYER_HEIGHT * 0.15
        float shadowW = PLAYER_WIDTH * 0.8f;
        float shadowH = PLAYER_HEIGHT * 0.15f;
        float shadowX = playerX + (PLAYER_WIDTH - shadowW) / 2f;  // центрируем
        float shadowY = playerY + breathOffset - shadowH * 0.5f;  // чуть ниже ног

        // Эллипс через circle (упрощённо) или rect с закруглением
        // Для MVP используем rect — в пиксель-арте тень часто квадратная
        shadowRenderer.rect(shadowX, shadowY, shadowW, shadowH);
        shadowRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);  // ← ВЫКЛЮЧАЕМ, чтобы не ломать следующий кадр
    }

    private void handleInput(float delta) {
        dashCooldown -= delta; // кулдаун тикает всегда

        // 1. Собираем направление (как DTO из полей запроса)
        float moveX = 0, moveY = 0;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) moveX += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) moveX -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.W)) moveY += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) moveY -= 1;
        boolean moving = (moveX != 0 || moveY != 0);

        // 2. Триггер рывка: тап Shift (ЛЮБОГО!) + движение + готов кулдаун
        boolean shiftTap = Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_RIGHT);
        if (shiftTap && moving && dashCooldown <= 0) {
            dashTimer = DASH_DURATION;
            dashCooldown = DASH_COOLDOWN;
            Gdx.app.log("DASH", "Тень. Бегство! timer=" + dashTimer); // ← отладка
        }

        // 3. Скорость: базовая или теневая
        float speed = PLAYER_SPEED;
        if (dashTimer > 0) {
            dashTimer -= delta;
            speed *= DASH_MULTIPLIER;
        }

        // 4. Движение + стены замка
        playerX += moveX * speed * delta;
        playerY += moveY * speed * delta;
        playerX = MathUtils.clamp(playerX, 0, worldWidth - PLAYER_WIDTH);
        playerY = MathUtils.clamp(playerY, 0, worldHeight - PLAYER_HEIGHT);
    }

    @Override
    public void resize(int width, int height) {
        // НЕ вызываем camera.setToOrtho! Viewport остаётся 800×600.
        // LibGDX сам растянет рендер 800×600 под размер окна.
        // worldWidth/worldHeight тоже НЕ меняем — это размер мира, а не окна.
    }

    // --- Обязательные методы Screen (пока пустые) ---

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        if (playerTexture != null) playerTexture.dispose();
        if (batch != null) batch.dispose();
        if (shadowRenderer != null) shadowRenderer.dispose();
        if (map != null) map.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
    }
}
