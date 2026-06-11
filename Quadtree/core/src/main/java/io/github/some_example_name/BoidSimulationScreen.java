package io.github.some_example_name;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

public class BoidSimulationScreen extends ScreenAdapter {

    private Boid[] boids; //lista de chamada
    private Texture boidTexture;
    private float spriteWidth = 16f; // Tamanho que a gente quer que apareça na tela
    private float spriteHeight = 16f; 

    private boolean useParallel = true; // Chavezinha pra ligar/desligar as threads
    private BitmapFont font; // Pra escrever o FPS na tela
    private SpriteBatch batch; //desenha imagens
    private ShapeRenderer shapeRenderer; // desenha as linhas verdes da QuadTree
    private QuadTree currentQuadtree; // A árvore do frame atual

    // Variáveis pra calcular o FPS
    private long lastFrameTime;
    private float averageFps = 0;
    private int fpsCount = 0;
    private long fpsStartTime = System.currentTimeMillis();

    public BoidSimulationScreen() {
        // Roda uma vez só quando a tela abre.
        boids = new Boid[800]; 
        for (int i = 0; i < boids.length; i++) {
            // Joga os bois em posições aleatórias pela tela
            boids[i] = new Boid((float)(Math.random() * 1920), (float)(Math.random() * 1080));
        }
        
        // Carrega a imagem da pastinha de assets
        boidTexture = new Texture(Gdx.files.internal("sprite_sprite.png")); 
        
        font = new BitmapFont();
        font.setColor(Color.WHITE);
        batch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer(); 
        lastFrameTime = 0;
    }
    
    // divide o trabalho em grupo
    private void updateBoidsParallel() {
        int numThreads = 4;
        Thread[] threads = new Thread[numThreads];

        int chunkSize = boids.length / numThreads;

        for (int t = 0; t < numThreads; t++) {
            final int start = t * chunkSize;
            final int end = (t == numThreads - 1) ? boids.length : (t + 1) * chunkSize;

            threads[t] = new Thread(() -> {
                // Cada thread faz o seu pedaço da lista sem atrapalhar a outra
                for (int i = start; i < end; i++) {
                    boids[i].update(currentQuadtree);
                }
            });
            threads[t].start(); // manda começar
        }

        // espera todo mundo terminar a parte deles antes de continuar
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void render(float delta) {

        // Botão de atalho pra trocar do modo paralelo pro sequencial na hora da apresentação
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            useParallel = !useParallel;
        }

        long frameStartTime = System.currentTimeMillis();

        // cria uma nova quadtree a cada posição atualizada pegando a tela inteira
        currentQuadtree = new QuadTree(new Rectangle(0, 0, 1920, 1080), 5); //condição de para de 5 boids restantes por subdivisão.
        for (Boid boid : boids) {
            currentQuadtree.insert(boid);
        }

        // Atualiza a logica
        if (useParallel) {
            updateBoidsParallel(); // Manda as threads trabalharem
        } else {
            // Faz um por um na mesma fila
            for (Boid boid : boids) {
                boid.update(currentQuadtree);
            }
        }

        // Render
        Gdx.gl.glClearColor(0, 0, 0, 1); // Pinta o fundo de preto
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); // Limpa o rastro do frame anterior
        
        //Desenha as as imagens
        batch.begin();
        for (Boid boid : boids) {
            float angle = boid.velocity.angleDeg(); // Descobre pra onde o boid quer olhar

            batch.draw(
                boidTexture, 
                boid.position.x - spriteWidth / 2, 
                boid.position.y - spriteHeight / 2, 
                spriteWidth / 2, // centro da imagem
                spriteHeight / 2, 
                spriteWidth, 
                spriteHeight, 
                1f, 
                1f, 
                angle, // Arotação
                0, 0, 
                boidTexture.getWidth(), 
                boidTexture.getHeight(), 
                false, false
            );
        }
        batch.end();

        // desenha as linhas da QuadTree
        // Sincroniza a câmera das linhas com a câmera dos sprites pra não desenhar torto
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        currentQuadtree.draw(shapeRenderer); // Manda a árvore se desenhar recursivamente
        shapeRenderer.end();

        // desenha os textinhos na tela
        lastFrameTime = System.currentTimeMillis() - frameStartTime;
        float frameTimeSeconds = lastFrameTime / 1000f;

        // calcilo de FPS
        fpsCount++;
        if (System.currentTimeMillis() - fpsStartTime >= 1000) {
            averageFps = fpsCount;
            fpsCount = 0;
            fpsStartTime = System.currentTimeMillis();
        }

        batch.begin();
        font.draw(batch, "Modo: " + (useParallel ? "Paralelo" : "Sequencial") + " (Mover desativado)", 10, 1050);
        font.draw(batch, String.format("Tempo por frame: %.4f s", frameTimeSeconds), 10, 1030);
        font.draw(batch, "FPS: " + averageFps, 10, 1010);
        font.draw(batch, "Boids: " + boids.length, 10, 990);
        batch.end();
    }
    
    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        boidTexture.dispose();
        shapeRenderer.dispose(); 
    }
}