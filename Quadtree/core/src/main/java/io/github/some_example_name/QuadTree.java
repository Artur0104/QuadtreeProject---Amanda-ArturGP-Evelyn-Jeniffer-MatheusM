package io.github.some_example_name;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class QuadTree {
    // área da tela que esse pedaço da árvore cuida
    private Rectangle boundary;
    // Quantos boids cabem aqui antes de ter que dividir o quadrado
    private int capacity;
    // lista da galera que tá dentro desse quadrado
    private List<Boid> boids;
    // Flag pra saber se esse quadrado já foi cortado em 4 ou não
    private boolean divided;

    // As 4 subdivisões feitas em cada quadrante
    private QuadTree northWest;
    private QuadTree northEast;
    private QuadTree southWest;
    private QuadTree southEast;

    public QuadTree(Rectangle boundary, int capacity) {
        this.boundary = boundary;
        this.capacity = capacity;
        this.boids = new ArrayList<>();
        this.divided = false; // Nasce inteiro, sem divisão
    }

    // método que corta o quadrado atual no meio pra fazer 4 menores
    public void subdivide() {
        float x = boundary.x;
        float y = boundary.y;
        float w = boundary.width;
        float h = boundary.height;
        float hw = w / 2; // Metade da largura
        float hh = h / 2; // Metade da altura

        // Cria as 4 subdivisões passando as coordenadas exatas de cada canto
        northEast = new QuadTree(new Rectangle(x + hw, y + hh, hw, hh), capacity);
        northWest = new QuadTree(new Rectangle(x, y + hh, hw, hh), capacity);
        southEast = new QuadTree(new Rectangle(x + hw, y, hw, hh), capacity);
        southWest = new QuadTree(new Rectangle(x, y, hw, hh), capacity);
        
        divided = true;

        // Pega a galera que tava no maior quadrado e joga pros quadradinhos menores
        for (Boid b : boids) {
            if (northWest.insert(b)) continue;
            if (northEast.insert(b)) continue;
            if (southWest.insert(b)) continue;
            if (southEast.insert(b)) continue;
        }
        
        // Limpa a lista desse nó, porque agora quem guarda os boids são os filhos
        boids.clear();
    }

    // Tenta enfiar um boid na árvore
    public boolean insert(Boid boid) {
        // Se o boid tá fora da área desse quadrado, nem olha pra ele
        if (!boundary.contains(boid.position.x, boid.position.y)) {
            return false;
        }

        // Se o quadrado ainda não foi dividido, o boid entra
        if (!divided) {
            boids.add(boid);

            // verificação condição de parada
            if (boids.size() == capacity) {
                subdivide();
            }
            return true;
        }

        // Se já tá dividido ,empurra o problema pros filhos. Algum deles vai aceitar o boid.
        if (northWest.insert(boid)) return true;
        if (northEast.insert(boid)) return true;
        if (southWest.insert(boid)) return true;
        if (southEast.insert(boid)) return true;

        return false; 
    }

    // Passa uma área  e ele devolve quem tá lá dentro.
    public List<Boid> query(Rectangle range, List<Boid> found) {
        // Se a área nem encosta nesse quadrado, ignora tudo e vaza
        if (!boundary.overlaps(range)) {
            return found;
        }

        // Se encosta, olha os boids que tão soltos aqui e vê se tão dentro da área de busca
        for (Boid b : boids) {
            if (range.contains(b.position.x, b.position.y)) {
                found.add(b); // adiciona quando acha
            }
        }

        // Se esse quadrado tem filhos, manda eles procurarem também
        if (divided) {
            northWest.query(range, found);
            northEast.query(range, found);
            southWest.query(range, found);
            southEast.query(range, found);
        }

        return found; // Devolve a lista com todo mundo que tava na área
    }

    // para ver a grade verde
    public void draw(ShapeRenderer renderer) {
        // Pinta a linha
        renderer.setColor(Color.GREEN);
        // Desenha o quadrado em volta da área dele
        renderer.rect(boundary.x, boundary.y, boundary.width, boundary.height);

        // Se tiver filhos, manda eles se desenharem também.
        if (divided) {
            northWest.draw(renderer);
            northEast.draw(renderer);
            southWest.draw(renderer);
            southEast.draw(renderer);
        }
    }
}