import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * GRAVITY ARCHITECT
 * Criado por Lincoln e Kayke.
 *
 * Um puzzle de fisica em tempo real: voce nao controla a nave, voce controla o ESPACO.
 * Crie pocos de gravidade (atratores) e repulsores para dobrar a trajetoria da sonda,
 * colete estrelas e entre no portal. Cada fase e gerada proceduralmente e o jogo
 * mostra uma previsao da trajetoria calculada pelo mesmo motor de fisica.
 *
 * Compilar: javac GravityArchitect.java
 * Executar: java GravityArchitect
 */
public class GravityArchitect {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Splash().start());
    }

    static void openGame() {
        JFrame f = new JFrame("Gravity Architect  -  Lincoln e Kayke");
        Game game = new Game();
        f.setContentPane(game);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setResizable(false);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
        game.requestFocusInWindow();
        game.startLoop();
    }

    static void drawCentered(Graphics2D g, String s, int cx, int y) {
        int w = g.getFontMetrics().stringWidth(s);
        g.drawString(s, cx - w / 2, y);
    }

    static void glow(Graphics2D g, double x, double y, double r, Color c, float alpha) {
        if (r <= 0) return;
        alpha = Math.max(0f, Math.min(1f, alpha));
        Color c0 = new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * alpha));
        Color c1 = new Color(c.getRed(), c.getGreen(), c.getBlue(), 0);
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r,
                new float[]{0f, 1f}, new Color[]{c0, c1}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    // ------------------------------------------------------------------ SPLASH

    static class Splash extends JFrame {
        final long t0 = System.currentTimeMillis();
        final SplashPanel panel = new SplashPanel();

        Splash() {
            setUndecorated(true);
            setContentPane(panel);
            panel.setPreferredSize(new Dimension(800, 450));
            pack();
            setLocationRelativeTo(null);
        }

        void start() {
            setVisible(true);
            Timer t = new Timer(16, null);
            // [BONUS] TELA INICIAL DE 5 SEGUNDOS: guarda a hora de abertura (t0), e a cada
            // 16 ms calcula quanto tempo passou. Quando chega em 5000 ms: fecha a tela
            // (dispose) e abre o jogo (openGame). A barra e o fade usam esse mesmo tempo.
            t.addActionListener(e -> {
                long el = System.currentTimeMillis() - t0;
                panel.elapsed = el;
                panel.repaint();
                if (el >= 5000) {
                    t.stop();
                    dispose();
                    openGame();
                }
            });
            t.start();
        }
    }

    static class SplashPanel extends JPanel {
        long elapsed = 0;
        final double[][] stars = new double[160][3];

        SplashPanel() {
            Random r = new Random(5);
            for (double[] s : stars) {
                s[0] = r.nextDouble() * 800;
                s[1] = r.nextDouble() * 450;
                s[2] = 0.4 + r.nextDouble() * 2;
            }
            setBackground(Color.BLACK);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            hints(g);
            int w = getWidth(), h = getHeight();
            double t = elapsed / 1000.0;
            g.setPaint(new GradientPaint(0, 0, new Color(5, 7, 26), 0, h, new Color(32, 10, 52)));
            g.fillRect(0, 0, w, h);

            for (double[] s : stars) {
                double x = (s[0] - t * s[2] * 45) % w;
                if (x < 0) x += w;
                float a = (float) (0.3 + 0.7 * Math.abs(Math.sin(t * s[2] + s[1])));
                g.setColor(new Color(1f, 1f, 1f, a));
                g.fill(new Ellipse2D.Double(x, s[1], s[2], s[2]));
            }

            int cx = w / 2, cy = h / 2 - 30;
            Color[] pc = {new Color(80, 210, 255), new Color(255, 100, 180), new Color(255, 210, 90)};
            for (int i = 0; i < 3; i++) {
                double rx = 260 + i * 55, ry = (60 + i * 18);
                g.setColor(new Color(255, 255, 255, 28));
                g.setStroke(new BasicStroke(1f));
                g.draw(new Ellipse2D.Double(cx - rx, cy + 40 - ry, rx * 2, ry * 2));
                double a = t * (1.3 - i * 0.3) + i * 2.1;
                double px = cx + Math.cos(a) * rx, py = cy + 40 + Math.sin(a) * ry;
                glow(g, px, py, 22, pc[i], 0.9f);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(px - 4, py - 4, 8, 8));
            }

            float fade = (float) Math.max(0, Math.min(1, Math.min(t / 0.9, (5.0 - t) / 0.6)));
            glow(g, cx, cy, 260, new Color(90, 60, 220), 0.35f * fade);

            g.setFont(new Font("SansSerif", Font.BOLD, 56));
            String title = "LINCOLN  E  KAYKE";
            for (int i = 6; i >= 1; i--) {
                g.setColor(new Color(80, 200, 255, (int) (14 * fade)));
                drawCentered(g, title, cx + 0, cy + 10 + 0);
                g.setStroke(new BasicStroke(i * 1.5f));
            }
            g.setColor(new Color(120, 220, 255, (int) (60 * fade)));
            drawCentered(g, title, cx + 2, cy + 12);
            g.setColor(new Color(255, 255, 255, (int) (255 * fade)));
            drawCentered(g, title, cx, cy + 10);

            g.setFont(new Font("SansSerif", Font.PLAIN, 20));
            g.setColor(new Color(190, 200, 255, (int) (200 * fade)));
            drawCentered(g, "a p r e s e n t a m", cx, cy + 50);

            float f2 = (float) Math.max(0, Math.min(1, (t - 1.6) / 0.9)) * (float) Math.max(0, Math.min(1, (5.0 - t) / 0.5));
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.setColor(new Color(255, 210, 90, (int) (255 * f2)));
            drawCentered(g, "G R A V I T Y   A R C H I T E C T", cx, cy + 130);

            int bw = 360, bx = cx - bw / 2, by = h - 50;
            g.setColor(new Color(255, 255, 255, 40));
            g.fillRoundRect(bx, by, bw, 8, 8, 8);
            g.setPaint(new GradientPaint(bx, 0, new Color(80, 210, 255), bx + bw, 0, new Color(255, 100, 180)));
            g.fillRoundRect(bx, by, (int) (bw * Math.min(1, t / 5.0)), 8, 8, 8);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g.setColor(new Color(200, 210, 255, 190));
            drawCentered(g, "carregando sistema...", cx, by - 10);
        }
    }

    // -------------------------------------------------------------------- GAME

    static class Well {
        double x, y;
        boolean attract;

        Well(double x, double y, boolean a) {
            this.x = x;
            this.y = y;
            this.attract = a;
        }
    }

    static class Particle {
        double x, y, vx, vy;
        int life, max;
        Color c;

        Particle(double x, double y, double vx, double vy, int life, Color c) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.max = life;
            this.c = c;
        }
    }

    static class Game extends JPanel implements ActionListener, MouseListener, KeyListener {
        static final int W = 1000, H = 650;

        enum State {MENU, PLAN, FLIGHT, WIN, DEAD, OVER}

        State state = State.MENU;
        int level = 1, score = 0, lives = 3, high = 0, tick = 0, flightTime = 0;
        int wellsMax = 3, lastGain = 0, starsGot = 0;
        boolean sound = true;
        String msg = "";
        double sx, sy, tx, ty, ang;

        final double[] p = new double[4];
        final double[] acc = new double[2];
        final List<Well> wells = new ArrayList<>();
        final List<double[]> hazards = new ArrayList<>();   // x, y, r
        final List<double[]> stars = new ArrayList<>();     // x, y, taken
        final List<double[]> asteroids = new ArrayList<>(); // cx, cy, ax, ay, phase, speed, r
        final List<double[]> trail = new ArrayList<>();
        final List<double[]> preview = new ArrayList<>();
        final List<Particle> parts = new ArrayList<>();
        final double[][] bg = new double[170][3];
        int previewResult = 0;
        final Path scoreFile = Paths.get(System.getProperty("user.home"), ".gravity_architect_score");
        final Timer timer = new Timer(16, this);

        Game() {
            setPreferredSize(new Dimension(W, H));
            setFocusable(true);
            addKeyListener(this);
            addMouseListener(this);
            Random r = new Random(11);
            for (double[] s : bg) {
                s[0] = r.nextDouble() * W;
                s[1] = r.nextDouble() * H;
                s[2] = 0.3 + r.nextDouble() * 1.8;
            }
            loadHigh();
            buildLevel();
        }

        void startLoop() {
            timer.start();
        }

        // ---- persistencia
        void loadHigh() {
            try {
                if (Files.exists(scoreFile))
                    high = Integer.parseInt(new String(Files.readAllBytes(scoreFile)).trim());
            } catch (Exception ignored) {
            }
        }

        void saveHigh() {
            if (score > high) high = score;
            try {
                Files.write(scoreFile, String.valueOf(high).getBytes());
            } catch (Exception ignored) {
            }
        }

        // ---- som sintetizado
        void tone(int hz, int ms, double vol) {
            if (!sound) return;
            new Thread(() -> {
                try {
                    AudioFormat af = new AudioFormat(22050f, 8, 1, true, false);
                    SourceDataLine l = AudioSystem.getSourceDataLine(af);
                    l.open(af);
                    l.start();
                    byte[] b = new byte[(int) (22050 * ms / 1000.0)];
                    for (int i = 0; i < b.length; i++) {
                        double env = 1.0 - (double) i / b.length;
                        b[i] = (byte) (Math.sin(2 * Math.PI * hz * i / 22050.0) * 127 * vol * env);
                    }
                    l.write(b, 0, b.length);
                    l.drain();
                    l.close();
                } catch (Throwable ignored) {
                }
            }).start();
        }

        // ---- geracao procedural da fase
        // ##################### PARTE 6: buildLevel() = monta uma fase nova #####################
        // Roda quando o jogo comeca ou quando voce passa de fase. As fases nao foram desenhadas
        // a mao: o programa SORTEIA onde fica cada coisa.
        void buildLevel() {
            // "Random" e o sorteador de numeros. O numero dentro dos parenteses e a "semente":
            // mesma semente = mesmos sorteios. Como a semente usa o numero da fase (level), a fase 5
            // sai IGUAL toda vez que alguem joga. (O "L" so avisa que o numero e grande.)
            Random r = new Random(level * 7919L + 13);
            // clear() esvazia as listas: apaga tudo da fase anterior (pocos, buracos, estrelas, asteroides).
            wells.clear();
            hazards.clear();
            stars.clear();
            asteroids.clear();
            sx = 70;                          // a sonda sempre comeca no X = 70 (lado esquerdo)
            sy = 150 + r.nextInt(H - 300);    // altura sorteada. nextInt(n) sorteia um numero inteiro de 0 ate n-1
            tx = W - 80;                      // o portal fica sempre perto da borda direita
            ty = 110 + r.nextInt(H - 220);    // altura do portal sorteada
            // dev = "erro de pontaria". Sorteia um numero entre -0.5 e +0.5 e multiplica por 0.30
            // (fase 1, erro pequeno) ou 0.55 (outras fases, erro maior).
            double dev = (r.nextDouble() - 0.5) * (level == 1 ? 0.30 : 0.55);
            // Math.atan2 calcula o angulo da linha reta ate o portal. Somando o erro (dev), a
            // sonda sai um pouco torta e ERRA o portal. E por isso que voce precisa dos pocos!
            ang = Math.atan2(ty - sy, tx - sx) + dev;
            // Quantos pocos voce pode usar: 3 + (fase / 2), com no maximo 7. Math.min escolhe o menor
            // dos dois numeros. (A divisao de inteiros joga fora a virgula: 3/2 = 1.)
            wellsMax = Math.min(3 + level / 2, 7);

            // Quantos buracos negros: o mesmo numero da fase, mas no maximo 8.
            int nh = Math.min(level, 8);
            for (int i = 0; i < nh; i++) {                    // repete uma vez para cada buraco negro
                for (int tries = 0; tries < 300; tries++) {   // tenta ate 300 vezes achar um lugar bom
                    double x, y;
                    if (i == 0) {
                        // O 1o buraco negro nasce BEM NO CAMINHO entre a sonda e o portal, para
                        // atrapalhar. f vai de 0.35 a 0.65 = entre 35% e 65% do caminho.
                        double f = 0.35 + r.nextDouble() * 0.3;
                        x = sx + (tx - sx) * f;
                        y = sy + (ty - sy) * f + (r.nextDouble() - 0.5) * 80;
                    } else {
                        // Os outros nascem em qualquer lugar do meio da tela.
                        x = 240 + r.nextDouble() * 540;
                        y = 80 + r.nextDouble() * (H - 120);
                    }
                    double rad = 16 + r.nextInt(10);          // tamanho do buraco: sorteado entre 16 e 25
                    // ok(...) confere se o lugar esta livre (sem estar colado em outra coisa).
                    // Se estiver, guarda o buraco na lista (X, Y e tamanho) e "break" para de tentar.
                    if (ok(x, y, rad + 70, 0)) {
                        hazards.add(new double[]{x, y, rad});
                        break;
                    }
                }
            }
            for (int i = 0; i < 3; i++) {                     // sempre 3 estrelas por fase
                for (int tries = 0; tries < 300; tries++) {
                    double x = 200 + r.nextDouble() * 600, y = 80 + r.nextDouble() * (H - 120);
                    if (ok(x, y, 55, 1)) {
                        stars.add(new double[]{x, y, 0});     // o 0 no final significa "ainda nao coletada"
                        break;
                    }
                }
            }
            // na = quantos asteroides. (fase - 2) / 2, nunca menos que 0 e no maximo 5.
            // Fases 1 a 3 = nenhum, fase 4 = 1, fase 6 = 2, e assim vai.
            int na = Math.min(Math.max(0, (level - 2) / 2), 5);
            for (int i = 0; i < na; i++) {
                double cx = 260 + r.nextDouble() * 480, cy = 150 + r.nextDouble() * (H - 300); // meio do balanco
                double a = r.nextDouble() * Math.PI;           // direcao do balanco
                double len = 70 + r.nextDouble() * 80;         // o quanto ele balanca
                // Cada asteroide e uma lista de 7 numeros: meio do balanco (X, Y), quanto vai pra cada
                // lado, ponto de partida do balanco, velocidade e tamanho. E essa lista que o astPos le.
                asteroids.add(new double[]{cx, cy, Math.cos(a) * len, Math.sin(a) * len,
                        r.nextDouble() * 6.28, 0.02 + r.nextDouble() * 0.025, 12 + r.nextInt(5)});
            }
            resetProbe();           // poe a sonda de volta no inicio
            state = State.PLAN;     // muda o jogo pro estado "planejando": espera voce clicar nos pocos
        }

        boolean ok(double x, double y, double clear, int mode) {
            if (Math.hypot(x - sx, y - sy) < 130 || Math.hypot(x - tx, y - ty) < 120) return false;
            for (double[] h : hazards) if (Math.hypot(x - h[0], y - h[1]) < clear + h[2]) return false;
            if (mode == 1) for (double[] s : stars) if (Math.hypot(x - s[0], y - s[1]) < 90) return false;
            return true;
        }

        void resetProbe() {
            p[0] = sx;
            p[1] = sy;
            p[2] = Math.cos(ang) * 3.2;
            p[3] = Math.sin(ang) * 3.2;
            trail.clear();
            flightTime = 0;
            starsGot = 0;
            for (double[] s : stars) s[2] = 0;
        }

        void newGame() {
            level = 1;
            score = 0;
            lives = 3;
            buildLevel();
        }

        // ---- fisica
        // ##################### PARTE 1: accel() = "quanto a sonda e puxada?" #####################
        // Pensa assim: cada poco e como um imã. Esse metodo olha onde a sonda esta e soma o
        // puxao de TODOS os imãs para descobrir pra que lado ela vai ser puxada.
        //
        // A linha de baixo e o "cabecalho" do metodo:
        //   void          -> esse metodo nao devolve nada com "return"; ele guarda a resposta no "o".
        //   double x, y   -> "double" e um numero com virgula. x e y = onde a sonda esta na tela.
        //   double[] o    -> os colchetes [] significam "lista de numeros". O "o" e uma caixinha
        //                    onde a resposta fica: o[0] = puxao pro lado, o[1] = puxao pra cima/baixo.
        void accel(double x, double y, double[] o) {
            // Cria dois numeros que comecam em 0: ax = puxao pro lado, ay = puxao pra cima/baixo.
            // Vamos ir somando o puxao de cada poco neles.
            double ax = 0, ay = 0;
            // "for (Well w : wells)" le assim: "para cada poco (w) da lista de pocos (wells), faca:".
            // Cada vez que voce clica na tela, entra um poco novo nessa lista.
            // Com 3 pocos, tudo dentro das chaves { } roda 3 vezes.
            for (Well w : wells) {
                // Aqui criamos 4 numeros de uma vez:
                //   dx = quanto o poco esta longe da sonda pro lado   (X do poco menos X da sonda)
                //   dy = quanto o poco esta longe da sonda pra cima/baixo
                //   d2 = a distancia ao quadrado (dx*dx + dy*dy). O "+ 400" e uma seguranca:
                //        evita o numero virar 0 quando a sonda passa bem em cima do poco
                //        (se virasse 0, a conta de baixo daria erro).
                //   d  = a distancia de verdade (Math.sqrt = raiz quadrada).
                double dx = w.x - x, dy = w.y - y, d2 = dx * dx + dy * dy + 400, d = Math.sqrt(d2);
                // f = "o tamanho do puxao" desse poco. Vamos por partes:
                //   (w.attract ? 1.0 : -0.9)  -> o "?" e um "se": SE o poco e atrator vale 1.0
                //                                (puxa), SENAO vale -0.9 (o negativo faz EMPURRAR).
                //   * 900.0                   -> a forca do poco. Aumentou esse numero = poco mais forte.
                //   / (d2 * d)                -> dividir pela distancia: quanto mais LONGE a sonda
                //                                esta, mais FRACO o puxao. Bem perto = puxao forte.
                double f = (w.attract ? 1.0 : -0.9) * 900.0 / (d2 * d);
                // "+=" quer dizer "soma e guarda". Soma o puxao desse poco no total.
                // Como soma de TODOS os pocos, a sonda pode ser puxada por varios ao mesmo tempo.
                ax += dx * f;
                ay += dy * f;
            }
            // Agora a mesma coisa para os buracos negros. "double[] h : hazards" = "para cada
            // buraco negro (h) da lista de buracos (hazards)". Cada buraco e uma lista com 3
            // numeros: h[0] = posicao X, h[1] = posicao Y, h[2] = tamanho (raio).
            for (double[] h : hazards) {
                // Mesmas contas de cima, so que usando a posicao do buraco negro.
                double dx = h[0] - x, dy = h[1] - y, d2 = dx * dx + dy * dy + 900, d = Math.sqrt(d2);
                // Aqui NAO tem o "se": buraco negro so puxa, nunca empurra.
                // "h[2] / 20.0" faz buraco MAIOR puxar MAIS forte.
                double f = 450.0 * (h[2] / 20.0) / (d2 * d);
                ax += dx * f; // soma junto com o puxao dos pocos
                ay += dy * f;
            }
            // Fim: guarda o puxao total na caixinha "o" para quem chamou usar.
            o[0] = ax;
            o[1] = ay;
        }

        // ##################### PARTE 2: integrate() = "anda a sonda um pouquinho" #####################
        // Esse metodo e o que faz a sonda SE MEXER e fazer curva. Ele e chamado varias vezes
        // por segundo e cada vez move a sonda um passinho.
        //   double[] s  -> lista com 4 numeros da sonda: s[0] = posicao X, s[1] = posicao Y,
        //                  s[2] = velocidade pro lado, s[3] = velocidade pra cima/baixo.
        //   double dt   -> o tamanho do passinho de tempo (a gente usa 0.5).
        void integrate(double[] s, double dt) {
            // Pergunta pro accel: "quanto a sonda esta sendo puxada aqui?". A resposta vai
            // pra lista "acc" (acc[0] = pro lado, acc[1] = pra cima/baixo).
            accel(s[0], s[1], acc);
            // O puxao muda a VELOCIDADE da sonda (ela acelera/desvia na direcao do poco).
            // Essas 2 linhas sao o que faz a sonda ENTORTAR perto de um poco.
            s[2] += acc[0] * dt;
            s[3] += acc[1] * dt;
            // sp = a velocidade total da sonda (Math.hypot junta a velocidade do lado com a de cima/baixo).
            double sp = Math.hypot(s[2], s[3]);
            // Se a sonda ficou rapida demais (mais de 7.5), a gente diminui. O "*=" multiplica e
            // guarda. Isso nao muda pra onde ela vai, so deixa ela mais lenta.
            // Sem isso, ao cair num buraco negro ela ficava tao rapida que atravessava tudo.
            if (sp > 7.5) {
                s[2] *= 7.5 / sp;
                s[3] *= 7.5 / sp;
            }
            // Por fim, a SONDA ANDA: posicao nova = posicao antiga + velocidade.
            // s[0] e s[1] sao justamente onde a bolinha branca e desenhada na tela.
            s[0] += s[2] * dt;
            s[1] += s[3] * dt;
        }
        // RESUMINDO A CURVA: toda vez que o integrate roda ele faz 3 coisas:
        //   1) ve o puxao   2) usa o puxao pra desviar a velocidade   3) anda um pouquinho.
        // Como isso se repete muitas vezes por segundo, cada desvio e pequeno, mas juntos
        // eles formam uma CURVA suave.

        // ##################### astPos(): onde o asteroide esta agora #####################
        // O asteroide fica indo e voltando. Math.sin da um numero que vai e volta entre -1 e 1,
        // e o "tick" (contador que sobe sozinho) faz esse numero mudar. Resultado: ele balanca.
        // "return new double[]{...}" devolve a posicao nova (X e Y) como uma lista de 2 numeros.
        double[] astPos(double[] a) {
            double k = Math.sin(a[4] + tick * a[5]);
            return new double[]{a[0] + a[2] * k, a[1] + a[3] * k};
        }

        // ##################### PARTE 3: check() = "a sonda bateu em alguma coisa?" #####################
        // Olha onde a sonda esta e responde com um numero:
        //   0 = nada aconteceu | 1 = bateu e morreu | 2 = saiu da tela | 3 = chegou no portal (ganhou!)
        //   "boolean ast" = verdadeiro/falso: "conta os asteroides?" (sim no voo de verdade, nao
        //   na linha pontilhada, porque asteroide se mexe e nao da pra prever).
        /** 0 = nada, 1 = destruido, 2 = fora do mapa, 3 = portal */
        int check(double x, double y, boolean ast) {
            // Math.hypot calcula a distancia entre dois pontos. Se a sonda chegou a menos de 26
            // pixels do portal, "return 3" termina o metodo na hora e responde "ganhou".
            if (Math.hypot(x - tx, y - ty) < 26) return 3;
            // Para cada buraco negro: se a distancia ate ele for menor que o tamanho dele (+5, que
            // e o tamanho da sonda), eles se tocaram: "return 1" = morreu.
            for (double[] h : hazards) if (Math.hypot(x - h[0], y - h[1]) < h[2] + 5) return 1;
            // So vale se ast for verdadeiro. Mesma conta, mas com os asteroides (que se mexem,
            // por isso pega a posicao deles agora com astPos).
            if (ast) for (double[] a : asteroids) {
                double[] q = astPos(a);
                if (Math.hypot(x - q[0], y - q[1]) < a[6] + 5) return 1;
            }
            // "||" quer dizer "OU". Se a sonda passou de qualquer borda da janela (esquerda, direita,
            // em cima ou embaixo), ela se perdeu no espaco: "return 2". W = largura, H = altura.
            if (x < -20 || x > W + 20 || y < -20 || y > H + 20) return 2;
            // Se passou por todos os testes, nao aconteceu nada: devolve 0 e o jogo segue.
            return 0;
        }

        // ##################### PARTE 4: computePreview() = a linha pontilhada #####################
        // O jogo "voa" uma sonda de mentira ate o final, sem mostrar, e vai anotando por onde ela
        // passou. Essas anotacoes viram a linha pontilhada que voce ve. Ele refaz isso a cada
        // quadro, por isso a linha muda NA HORA que voce coloca um poco.
        void computePreview() {
            // preview = a lista de pontos da linha. clear() apaga a linha antiga pra desenhar a nova.
            preview.clear();
            // Cria a sonda de mentira: lista com {X, Y, velocidade pro lado, velocidade pra cima/baixo}.
            // Ela comeca no ponto de partida (sx, sy) e sai na direcao do angulo "ang".
            // Math.cos e Math.sin transformam o angulo em "quanto vai pro lado" e "quanto vai pra cima".
            double[] s = {sx, sy, Math.cos(ang) * 3.2, Math.sin(ang) * 3.2};
            // previewResult guarda como a viagem terminou. Comeca em 0 (nao terminou ainda).
            previewResult = 0;
            // O "for" repete no maximo 1100 vezes. "i" e o contador (vai de 0 ate 1099).
            for (int i = 0; i < 1100; i++) {
                // Anda a sonda de mentira um passo, com a MESMA funcao da sonda de verdade.
                // Por isso a linha pontilhada mostra exatamente o caminho real.
                integrate(s, 0.5);
                // "i % 3 == 0": o "%" e o resto da divisao, so da 0 quando i e 0, 3, 6, 9...
                // Entao anota so 1 ponto a cada 3 passos (senao a linha ficaria um risco continuo).
                // Cada ponto anotado vira uma bolinha da linha pontilhada na tela.
                if (i % 3 == 0) preview.add(new double[]{s[0], s[1]});
                // Pergunta pro check: "a sonda de mentira bateu em algo?" e guarda a resposta em c.
                int c = check(s[0], s[1], false);
                // Se c nao for 0, algo aconteceu. Guarda o resultado e "break" para o for.
                // Se for 3 (chegou no portal) o fim da linha fica VERDE; senao fica um X VERMELHO.
                if (c != 0) {
                    previewResult = c;
                    preview.add(new double[]{s[0], s[1]});
                    break;
                }
            }
        }

        // ---- eventos
        void burst(double x, double y, Color c, int n) {
            Random r = new Random();
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * 6.283, sp = 0.5 + r.nextDouble() * 3.5;
                parts.add(new Particle(x, y, Math.cos(a) * sp, Math.sin(a) * sp, 25 + r.nextInt(30), c));
            }
        }

        void die(String why) {
            burst(p[0], p[1], new Color(255, 120, 60), 70);
            tone(110, 400, 0.8);
            msg = why;
            lives--;
            if (lives <= 0) {
                state = State.OVER;
                saveHigh();
            } else state = State.DEAD;
        }

        void win() {
            int timeBonus = Math.max(0, 600 - flightTime) * 2;
            lastGain = 1000 + level * 100 + starsGot * 300 + (wellsMax - wells.size()) * 150 + timeBonus;
            score += lastGain;
            saveHigh();
            burst(tx, ty, new Color(90, 255, 160), 90);
            tone(660, 120, 0.7);
            tone(880, 220, 0.7);
            state = State.WIN;
        }

        // ##################### PARTE 7: actionPerformed() = o "coracao" do jogo #####################
        // Um relogio (Timer) chama esse metodo sozinho a cada 16 milissegundos, ou seja, uns
        // 60 vezes por segundo. Cada vez que ele roda e como UM QUADRO de um video.
        // (O "@Override" so avisa o Java que estamos preenchendo um metodo que ele ja espera.)
        @Override
        public void actionPerformed(ActionEvent e) {
            // tick++ soma 1 no contador de quadros. As animacoes usam esse contador pra se mexer.
            tick++;
            // Cuida das particulas (as bolinhas das explosoes). O "for" conta de TRAS PRA FRENTE
            // (i-- ate chegar em 0) porque aqui dentro a gente apaga itens da lista, e assim nao
            // pula nenhum. "parts" e a lista de particulas e parts.get(i) pega a de numero i.
            for (int i = parts.size() - 1; i >= 0; i--) {
                Particle q = parts.get(i);
                q.x += q.vx;       // anda pro lado
                q.y += q.vy;       // anda pra cima/baixo
                q.vx *= 0.97;      // perde 3% da velocidade a cada quadro (vai ficando mais lenta)
                q.vy *= 0.97;
                // "--q.life" tira 1 da vida da particula. Quando chega em 0, remove(i) apaga ela e some da tela.
                if (--q.life <= 0) parts.remove(i);
            }
            // "state" diz em que fase do jogo estamos. Se for PLAN (planejando), recalcula a linha
            // pontilhada (PARTE 4). Por isso ela se atualiza quando voce coloca um poco.
            if (state == State.PLAN) computePreview();
            // Se for FLIGHT (sonda voando), roda a fisica de verdade:
            if (state == State.FLIGHT) {
                // Roda 2 passinhos de fisica por quadro. "&& state == State.FLIGHT" significa "e
                // enquanto ainda estiver voando": se a sonda morrer ou ganhar, para na hora.
                for (int i = 0; i < 2 && state == State.FLIGHT; i++) {
                    // "p" e a sonda DE VERDADE. Usa o mesmo integrate da previsao.
                    integrate(p, 0.5);
                    // Para cada estrela da lista: s[2] == 0 quer dizer "ainda nao peguei". Se a sonda
                    // chegou a menos de 16 pixels dela, pegou:
                    for (double[] s : stars)
                        if (s[2] == 0 && Math.hypot(p[0] - s[0], p[1] - s[1]) < 16) {
                            s[2] = 1;                                    // marca como pega (ela some da tela)
                            starsGot++;                                  // +1 estrela (vale 300 pontos)
                            burst(s[0], s[1], new Color(255, 220, 90), 25); // solta 25 bolinhas amarelas
                            tone(990, 90, 0.5);                          // toca um som agudo curtinho
                        }
                    // Pergunta pro check (PARTE 3) se algo aconteceu. "true" = conta os asteroides.
                    int c = check(p[0], p[1], true);
                    if (c == 3) win();                                      // 3 = chegou no portal: ganhou
                    else if (c == 1) die("A sonda foi destruida!");        // 1 = bateu: perde uma vida
                    else if (c == 2) die("A sonda se perdeu no espaco!");  // 2 = saiu da tela
                }
                // Se continua voando:
                if (state == State.FLIGHT) {
                    // trail = lista dos ultimos lugares por onde a sonda passou (o rastro brilhante).
                    trail.add(new double[]{p[0], p[1]});
                    // Guarda so 90 pontos. Se passar, remove(0) apaga o mais antigo, e o rastro nao cresce pra sempre.
                    if (trail.size() > 90) trail.remove(0);
                    // flightTime conta quantos quadros ja voou. Passou de 1500 (uns 25 segundos): acabou o tempo.
                    if (++flightTime > 1500) die("Tempo esgotado!");
                }
            }
            // repaint() manda o Java redesenhar a tela com tudo que mudou acima.
            repaint();
        }

        // ---- entrada
        @Override
        public void mousePressed(MouseEvent e) {
            if (state != State.PLAN && state != State.FLIGHT) return;
            double x = e.getX(), y = e.getY();
            if (y < 50) return;
            for (int i = 0; i < wells.size(); i++) {
                Well w = wells.get(i);
                if (Math.hypot(w.x - x, w.y - y) < 22) {
                    wells.remove(i);
                    tone(300, 60, 0.4);
                    return;
                }
            }
            if (wells.size() < wellsMax) {
                boolean att = !SwingUtilities.isRightMouseButton(e);
                wells.add(new Well(x, y, att));
                burst(x, y, att ? new Color(60, 200, 255) : new Color(255, 90, 170), 14);
                tone(att ? 520 : 380, 80, 0.4);
            } else tone(150, 80, 0.4);
        }

        @Override
        public void keyPressed(KeyEvent e) {
            int k = e.getKeyCode();
            if (k == KeyEvent.VK_M) sound = !sound;
            if (k == KeyEvent.VK_SPACE) {
                switch (state) {
                    case MENU: newGame(); break;
                    case PLAN: state = State.FLIGHT; tone(440, 100, 0.5); break;
                    case WIN: level++; buildLevel(); break;
                    case DEAD: resetProbe(); state = State.PLAN; break;
                    case OVER: state = State.MENU; break;
                    default: break;
                }
            }
            if (k == KeyEvent.VK_R && state == State.FLIGHT) {
                resetProbe();
                state = State.PLAN;
            }
            if (k == KeyEvent.VK_C && (state == State.PLAN || state == State.FLIGHT)) wells.clear();
        }

        @Override public void keyReleased(KeyEvent e) {}
        @Override public void keyTyped(KeyEvent e) {}
        @Override public void mouseClicked(MouseEvent e) {}
        @Override public void mouseReleased(MouseEvent e) {}
        @Override public void mouseEntered(MouseEvent e) {}
        @Override public void mouseExited(MouseEvent e) {}

        // ---- desenho
        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            hints(g);

            g.setPaint(new GradientPaint(0, 0, new Color(5, 7, 24), 0, H, new Color(26, 9, 46)));
            g.fillRect(0, 0, W, H);
            glow(g, 220, 520, 380, new Color(80, 40, 200), 0.18f);
            glow(g, 800, 150, 320, new Color(0, 160, 200), 0.14f);
            for (double[] s : bg) {
                double x = (s[0] - tick * s[2] * 0.15) % W;
                if (x < 0) x += W;
                float a = (float) (0.25 + 0.5 * Math.abs(Math.sin(tick * 0.02 * s[2] + s[1])));
                g.setColor(new Color(1f, 1f, 1f, a));
                g.fill(new Ellipse2D.Double(x, s[1], s[2], s[2]));
            }

            // emissor
            glow(g, sx, sy, 40, new Color(80, 210, 255), 0.5f);
            g.setColor(new Color(120, 220, 255));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(sx - 11, sy - 11, 22, 22));

            // portal
            glow(g, tx, ty, 70, new Color(60, 255, 150), 0.45f);
            for (int i = 0; i < 3; i++) {
                double r = 12 + i * 9 + 2 * Math.sin(tick * 0.08 + i);
                g.setColor(new Color(90, 255, 170, 220 - i * 60));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[]{10, 6}, i % 2 == 0 ? (tick * 0.6f) % 16f : 16f - (tick * 0.6f) % 16f));
                g.draw(new Ellipse2D.Double(tx - r, ty - r, r * 2, r * 2));
            }

            // estrelas coletaveis
            for (double[] s : stars) {
                if (s[2] == 1) continue;
                glow(g, s[0], s[1], 28, new Color(255, 220, 90), 0.6f);
                Path2D.Double star = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = (i % 2 == 0) ? 10 : 4.5;
                    double a = tick * 0.03 + i * Math.PI / 5 - Math.PI / 2;
                    double x = s[0] + Math.cos(a) * r, y = s[1] + Math.sin(a) * r;
                    if (i == 0) star.moveTo(x, y);
                    else star.lineTo(x, y);
                }
                star.closePath();
                g.setColor(new Color(255, 230, 110));
                g.fill(star);
            }

            // buracos negros
            for (double[] h : hazards) {
                glow(g, h[0], h[1], h[2] * 3.2, new Color(255, 70, 40), 0.5f);
                g.setColor(Color.BLACK);
                g.fill(new Ellipse2D.Double(h[0] - h[2], h[1] - h[2], h[2] * 2, h[2] * 2));
                g.setColor(new Color(255, 140, 60));
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[]{9, 6}, tick * 0.5f));
                double rr = h[2] + 7;
                g.draw(new Ellipse2D.Double(h[0] - rr, h[1] - rr, rr * 2, rr * 2));
            }

            // asteroides
            for (double[] a : asteroids) {
                double[] q = astPos(a);
                g.setColor(new Color(90, 90, 105));
                g.fill(new Ellipse2D.Double(q[0] - a[6], q[1] - a[6], a[6] * 2, a[6] * 2));
                g.setColor(new Color(60, 60, 75));
                g.fill(new Ellipse2D.Double(q[0] - a[6] * 0.5, q[1] - a[6] * 0.3, a[6] * 0.5, a[6] * 0.5));
                g.setColor(new Color(255, 110, 80));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new Ellipse2D.Double(q[0] - a[6], q[1] - a[6], a[6] * 2, a[6] * 2));
            }

            // previsao
            if (state == State.PLAN) {
                for (int i = 0; i < preview.size(); i++) {
                    double[] q = preview.get(i);
                    g.setColor(new Color(255, 255, 255, Math.max(30, 170 - i * 170 / Math.max(1, preview.size()))));
                    g.fill(new Ellipse2D.Double(q[0] - 1.8, q[1] - 1.8, 3.6, 3.6));
                }
                if (!preview.isEmpty()) {
                    double[] q = preview.get(preview.size() - 1);
                    boolean good = previewResult == 3;
                    g.setColor(good ? new Color(90, 255, 170) : new Color(255, 90, 90));
                    g.setStroke(new BasicStroke(2.5f));
                    if (good) g.draw(new Ellipse2D.Double(q[0] - 8, q[1] - 8, 16, 16));
                    else {
                        double qx = Math.max(10, Math.min(W - 10, q[0])), qy = Math.max(55, Math.min(H - 10, q[1]));
                        g.drawLine((int) qx - 7, (int) qy - 7, (int) qx + 7, (int) qy + 7);
                        g.drawLine((int) qx - 7, (int) qy + 7, (int) qx + 7, (int) qy - 7);
                    }
                }
            }

            // ##################### PARTE 8: os aneis girando em volta dos pocos #####################
            // Nao tem imagem nem GIF. A cada quadro o jogo DESENHA os aneis de novo, e usa o
            // contador "tick" (que sobe sozinho) pra mudar o tamanho deles. Isso cria a animacao.
            // "for (Well w : wells)" = "para cada poco da lista de pocos".
            for (Well w : wells) {
                // Escolhe a cor: o "?" e um "se". Atrator = azul, repulsor = rosa.
                // Os 3 numeros sao a mistura de Vermelho, Verde e Azul (de 0 a 255).
                Color c = w.attract ? new Color(60, 200, 255) : new Color(255, 90, 170);
                // glow(...) e um metodo nosso (la em cima no arquivo): pinta aquele brilho suave
                // redondo em volta do poco. Os numeros sao: onde, tamanho (75), cor e transparencia.
                glow(g, w.x, w.y, 75, c, 0.45f);
                // Esse "for" roda 3 vezes (k = 0, 1, 2). Cada vez desenha 1 anel. Total: 3 aneis por poco.
                for (int k = 0; k < 3; k++) {
                    // ph = em que ponto da animacao o anel esta, sempre entre 0 e 1.
                    //   tick * 0.02 -> cresce um pouquinho a cada quadro.
                    //   + k / 3.0   -> cada anel comeca num ponto diferente (por isso os 3 nao ficam iguais).
                    //   % 1.0       -> quando passa de 1 volta pra 0: o anel "renasce" e a animacao repete.
                    double ph = (tick * 0.02 + k / 3.0) % 1.0;
                    // r = tamanho do anel. Atrator: comeca grande (60) e vai a 0 = o anel ENCOLHE,
                    // parece que esta sugando. Repulsor: comeca em 0 e vai a 60 = o anel CRESCE,
                    // parece que esta empurrando. O Math.max(2, ...) impede o tamanho de ser 0.
                    double r = Math.max(2, w.attract ? 60 * (1 - ph) : 60 * ph);
                    // al = transparencia do anel (de 0 a 1). O "(float)" so converte o tipo do numero.
                    // Os aneis vao sumindo conforme se afastam, pra nao ficar um corte feio.
                    float al = (float) (w.attract ? ph : 1 - ph);
                    // Escolhe a cor do pincel: mesmo vermelho, verde e azul do poco, mais um 4o numero
                    // que e a transparencia (0 a 255). "(int)" transforma em numero inteiro.
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (200 * al)));
                    // Define a grossura da linha do anel.
                    g.setStroke(new BasicStroke(1.8f));
                    // Desenha o circulo. O Java pede o canto de cima-esquerda e o tamanho do quadrado
                    // que cabe o circulo: por isso "centro menos raio" (w.x - r) e largura = r * 2.
                    g.draw(new Ellipse2D.Double(w.x - r, w.y - r, r * 2, r * 2));
                }
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(w.x - 6, w.y - 6, 12, 12));
                g.setColor(c);
                g.fill(new Ellipse2D.Double(w.x - 3.5, w.y - 3.5, 7, 7));
            }

            // rastro e sonda
            for (int i = 1; i < trail.size(); i++) {
                double[] a = trail.get(i - 1), b = trail.get(i);
                g.setColor(new Color(160, 230, 255, (int) (200.0 * i / trail.size())));
                g.setStroke(new BasicStroke(1f + 3f * i / trail.size(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine((int) a[0], (int) a[1], (int) b[0], (int) b[1]);
            }
            if (state == State.PLAN || state == State.FLIGHT) {
                glow(g, p[0], p[1], 26, new Color(160, 230, 255), 0.8f);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(p[0] - 5, p[1] - 5, 10, 10));
            }

            // particulas
            for (Particle q : parts) {
                g.setColor(new Color(q.c.getRed(), q.c.getGreen(), q.c.getBlue(), (int) (255.0 * q.life / q.max)));
                g.fill(new Ellipse2D.Double(q.x - 1.5, q.y - 1.5, 3, 3));
            }

            drawHud(g);
            drawOverlay(g);
        }

        void drawHud(Graphics2D g) {
            if (state == State.MENU) return;
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, W, 44);
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.setColor(new Color(255, 210, 90));
            g.drawString("FASE " + level, 18, 29);
            g.setColor(Color.WHITE);
            drawCentered(g, "PONTOS  " + score + "     RECORDE  " + Math.max(high, score), W / 2, 29);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.setColor(new Color(200, 210, 255));
            g.drawString("Pocos", W - 270, 28);
            for (int i = 0; i < wellsMax; i++) {
                g.setColor(i < wellsMax - wells.size() ? new Color(80, 210, 255) : new Color(255, 255, 255, 50));
                g.fill(new Ellipse2D.Double(W - 215 + i * 18, 19, 11, 11));
            }
            g.setColor(new Color(200, 210, 255));
            g.drawString("Vidas", W - 105, 28);
            for (int i = 0; i < 3; i++) {
                g.setColor(i < lives ? new Color(255, 90, 120) : new Color(255, 255, 255, 50));
                g.fill(new Ellipse2D.Double(W - 60 + i * 18, 19, 11, 11));
            }
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g.setColor(new Color(255, 255, 255, 150));
            String hint = state == State.FLIGHT
                    ? "R: voltar ao planejamento   |   clique: adicionar/remover poco durante o voo   |   M: som"
                    : "Clique esquerdo: atrator   |   Clique direito: repulsor   |   clique num poco: remover   |   C: limpar   |   ESPACO: lancar";
            drawCentered(g, hint, W / 2, H - 12);
        }

        void overlay(Graphics2D g, String title, Color c, String... lines) {
            g.setColor(new Color(0, 0, 10, 170));
            g.fillRect(0, 0, W, H);
            g.setFont(new Font("SansSerif", Font.BOLD, 46));
            g.setColor(c);
            drawCentered(g, title, W / 2, 200);
            g.setFont(new Font("SansSerif", Font.PLAIN, 19));
            int y = 260;
            for (String s : lines) {
                g.setColor(s.startsWith(">") ? new Color(255, 210, 90) : new Color(225, 230, 255));
                drawCentered(g, s.startsWith(">") ? s.substring(1) : s, W / 2, y);
                y += 32;
            }
        }

        void drawOverlay(Graphics2D g) {
            switch (state) {
                case MENU:
                    overlay(g, "GRAVITY ARCHITECT", new Color(120, 220, 255),
                            "Dobre o espaco. Guie a sonda ate o portal.",
                            "",
                            "Clique ESQUERDO cria um atrator (puxa a sonda).",
                            "Clique DIREITO cria um repulsor (empurra a sonda).",
                            "Buracos negros te puxam e destroem. Colete as 3 estrelas.",
                            "A linha pontilhada mostra a trajetoria prevista.",
                            "",
                            ">Pressione ESPACO para comecar",
                            "Recorde: " + high + "    |    Por Lincoln e Kayke");
                    break;
                case WIN:
                    overlay(g, "FASE " + level + " COMPLETA!", new Color(90, 255, 170),
                            "+" + lastGain + " pontos   (estrelas: " + starsGot + "/3)",
                            "Pontos totais: " + score,
                            "",
                            ">ESPACO para a proxima fase");
                    break;
                case DEAD:
                    overlay(g, msg, new Color(255, 110, 90),
                            "Vidas restantes: " + lives,
                            "",
                            ">ESPACO para tentar de novo (seus pocos sao mantidos)");
                    break;
                case OVER:
                    overlay(g, "FIM DE JOGO", new Color(255, 90, 120),
                            "Voce chegou a fase " + level + " com " + score + " pontos.",
                            "Recorde: " + high,
                            "",
                            ">ESPACO para voltar ao menu");
                    break;
                default:
                    break;
            }
        }
    }
}
