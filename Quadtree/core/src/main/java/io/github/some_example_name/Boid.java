package io.github.some_example_name;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class Boid {
    // Onde o boid tá no mapa
    public Vector2 position;
    // Pra onde ele tá olhando/querendo ir
    public Vector2 velocity;

    public Boid(float x, float y) {
        this.position = new Vector2(x, y);
        
        // Sorteia uma direção inicial pro bicho não nascer olhando pro nada.pra garantir que a forçasó aponta a direção.
        this.velocity = new Vector2((float)Math.random()*2-1, (float)Math.random()*2-1).nor();
    }

    public void update(QuadTree quadtree) {
        // As três regras de ouro pra fazer o grupo funcionar:
        Vector2 alignment = new Vector2();  // copiar a direção da galera
        Vector2 cohesion = new Vector2();   // ir pro centro do grupo
        Vector2 separation = new Vector2(); // fugir pra não bater no amiguinho

        int count = 0; // Quantos vizinhos ele achou
        
        // Em vez de testar contra todos os boids da tela,a gente cria um quadradinho de visão em volta dele.
        Rectangle perceptionRadius = new Rectangle(position.x - 50, position.y - 50, 100, 100);
        List<Boid> localBoids = new ArrayList<>();
        
        // Pede pra QuadTree entregar só os boids que tão nesse quadradinho
        quadtree.query(perceptionRadius, localBoids);

        for (Boid other : localBoids) {
            // ele não se compara com ele mesmo
            if (other == this) continue;

            // Calcula a distância real até o outro boid
            float distance = this.position.dst(other.position);
            
            // Se o cara tá perto o suficiente
            if (distance < 50) {
                // Soma a direção que o vizinho tá indo
                alignment.add(other.velocity);
                
                // Soma a posição do vizinho
                cohesion.add(other.position);
                
                // Quanto mais perto o vizinho tiver, mais forte é o empurrão pra longe
                separation.add(new Vector2(this.position).sub(other.position).scl(1 / distance));
                
                count++; // Marca que achou mais um cara no grupo
            }
        }

        // Se ele não tá sozinho no mundo, tira a média de tudo
        if (count > 0) {
            // Divide por quantos achou e pega só a direção
            alignment.scl(1f / count).nor();
            
            // Acha o centro do grupo e aponta pra lá
            cohesion.scl(1f / count).sub(this.position).nor();
            
            // Tira a média da força de repulsão
            separation.scl(1f / count).nor();
        }

        // Soma as três vontades dele pra ver pra onde ele vai de verdade
        Vector2 acceleration = new Vector2();
        acceleration.add(alignment).add(cohesion).add(separation);
        
        // Joga essa decisão na velocidade e coloca um limite pra não virar o flash.
        velocity.add(acceleration).limit(2);
        
        // pega a velocidade calculada e soma na posição pra andara
        position.add(velocity);

        // Resolução da tela
        float screenWidth = 1920;
        float screenHeight = 1080;
        
        // se sair de um lado da tela, aparece do outro.
        if (position.x < 0) position.x = screenWidth;
        if (position.x > screenWidth) position.x = 0;
        if (position.y < 0) position.y = screenHeight;
        if (position.y > screenHeight) position.y = 0;
    }
}