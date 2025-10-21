import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.*;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import javax.swing.*;

public class SmartPacMan extends JFrame {

    public SmartPacMan() {
        setTitle("Smart Pac-Man (Intelligent Ghosts)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        setContentPane(new GamePanel());
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SmartPacMan::new);
    }
}

class GamePanel extends JPanel implements ActionListener, KeyListener {

    private final int ROWS = 15, COLS = 21, TILE = 32;
    private final int PANEL_W = COLS * TILE, PANEL_H = ROWS * TILE + 60;
    private int[][] grid;
    private Point pac, dir = new Point(0, 0);
    private boolean autoMode = false;
    private javax.swing.Timer timer;
    private final int FPS = 150;

    private int pelletsTotal = 0, score = 0;
    private boolean running = false;

    private final JButton startBtn = new JButton("Start");
    private final JButton resetBtn = new JButton("Reset");
    private final JToggleButton autoToggle = new JToggleButton("Auto: OFF");

    private final Point[] ghosts = { new Point(ROWS - 2, COLS - 2), new Point(ROWS - 2, 1) };
    private final Random rand = new Random();

    public GamePanel() {
        setPreferredSize(new java.awt.Dimension(PANEL_W, PANEL_H));
        setBackground(Color.BLACK);
        setLayout(null);
        setFocusable(true);
        addKeyListener(this);
        requestFocusInWindow();

        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { requestFocusInWindow(); }
        });

        startBtn.setBounds(10, PANEL_H - 50, 100, 36);
        resetBtn.setBounds(120, PANEL_H - 50, 100, 36);
        autoToggle.setBounds(230, PANEL_H - 50, 120, 36);

        add(startBtn); add(resetBtn); add(autoToggle);

        startBtn.addActionListener(e -> startGame());
        resetBtn.addActionListener(e -> resetGame());
        autoToggle.addActionListener(e -> toggleAuto());

        timer = new javax.swing.Timer(FPS, this);

        initLevel();
    }

    private void initLevel() {
        grid = new int[ROWS][COLS];
        pelletsTotal = 0; score = 0;

        for(int r=0;r<ROWS;r++)
            for(int c=0;c<COLS;c++)
                if(r==0||r==ROWS-1||c==0||c==COLS-1) grid[r][c]=0;
                else grid[r][c]=2;

        for(int r=2;r<ROWS-2;r+=2)
            for(int c=2;c<COLS-2;c+=4){
                grid[r][c]=0; if(c+1<COLS-1) grid[r][c+1]=0;
            }

        for(int r=1;r<ROWS-1;r++)
            if(r%3==0)
                for(int c=1;c<COLS-1;c++)
                    if(grid[r][c]!=0) grid[r][c]=1;

        pac = new Point(1,1); grid[pac.y][pac.x]=1;

        for(int r=0;r<ROWS;r++)
            for(int c=0;c<COLS;c++)
                if(grid[r][c]==2) pelletsTotal++;

        ghosts[0].setLocation(ROWS-2,COLS-2);
        ghosts[1].setLocation(ROWS-2,1);

        running=false;
        repaint();
    }

    private void startGame(){ if(running) return; running=true; timer.start(); requestFocusInWindow(); }
    private void resetGame(){ timer.stop(); autoMode=false; autoToggle.setSelected(false); autoToggle.setText("Auto: OFF"); dir.setLocation(0,0); initLevel(); requestFocusInWindow(); }
    private void toggleAuto(){ autoMode=autoToggle.isSelected(); autoToggle.setText(autoMode?"Auto: ON":"Auto: OFF"); requestFocusInWindow(); }

    @Override
    public void actionPerformed(ActionEvent e){
        if(!running) return;

        if(autoMode){
            List<Point> path = bfsToNearestPellet();
            if(path!=null && path.size()>=2){
                Point next = path.get(1);
                dir.setLocation(next.x-pac.x, next.y-pac.y);
            } else dir.setLocation(0,0);
        }

        // Move Pac-Man
        if(dir.x!=0||dir.y!=0){
            int nx=pac.x+dir.x, ny=pac.y+dir.y;
            if(inBounds(nx,ny)&&grid[ny][nx]!=0){
                pac.setLocation(nx,ny);
                if(grid[ny][nx]==2){ grid[ny][nx]=1; score++; }
                if(score>=pelletsTotal){ timer.stop(); running=false; JOptionPane.showMessageDialog(this,"You cleared all pellets!","Victory",JOptionPane.INFORMATION_MESSAGE); }
            } else dir.setLocation(0,0);
        }

        // Move ghosts intelligently (semi-random AI)
        for(int i=0;i<ghosts.length;i++){
            moveGhostIntelligent(i);
            if(ghosts[i].equals(pac)){
                timer.stop(); running=false; JOptionPane.showMessageDialog(this,"Game Over! Caught by ghost.","Game Over",JOptionPane.ERROR_MESSAGE);
            }
        }

        repaint();
    }

    // Intelligent Ghost AI
    private void moveGhostIntelligent(int i){
        Point g = ghosts[i];
        int[][] movesArr = {{1,0},{-1,0},{0,1},{0,-1}};
        Point bestMove = new Point(0,0);
        int bestDist = Integer.MAX_VALUE;

        // Evaluate all possible moves
        for(int[] m : movesArr){
            int nx = g.x + m[0], ny = g.y + m[1];
            if(inBounds(nx, ny) && grid[ny][nx] != 0){
                int dist = Math.abs(nx - pac.x) + Math.abs(ny - pac.y); // Manhattan
                if(dist < bestDist){
                    bestDist = dist;
                    bestMove.setLocation(m[0], m[1]);
                }
            }
        }

        // Random factor: 30% chance to move randomly
        if(rand.nextInt(100) < 30){
            List<Point> validMoves = new LinkedList<>();
            for(int[] m : movesArr){
                int nx = g.x + m[0], ny = g.y + m[1];
                if(inBounds(nx, ny) && grid[ny][nx] != 0)
                    validMoves.add(new Point(m[0], m[1]));
            }
            if(!validMoves.isEmpty()){
                bestMove = validMoves.get(rand.nextInt(validMoves.size()));
            }
        }

        // Move ghost
        g.translate(bestMove.x, bestMove.y);
    }

    private java.util.List<Point> bfsToNearestPellet(){
        boolean[][] visited=new boolean[ROWS][COLS];
        Point[][] parent=new Point[ROWS][COLS];
        Queue<Point> q=new LinkedList<>();
        q.add(new Point(pac.x,pac.y)); visited[pac.y][pac.x]=true;

        Point found=null;
        while(!q.isEmpty()){
            Point p=q.poll();
            if(grid[p.y][p.x]==2){ found=p; break; }
            int[][] moves={{1,0},{-1,0},{0,1},{0,-1}};
            for(int[] m:moves){
                int nx=p.x+m[0], ny=p.y+m[1];
                if(inBounds(nx,ny)&&!visited[ny][nx]&&grid[ny][nx]!=0){
                    visited[ny][nx]=true; parent[ny][nx]=p; q.add(new Point(nx,ny));
                }
            }
        }

        if(found==null) return null;
        LinkedList<Point> path=new LinkedList<>();
        Point cur=found;
        while(cur!=null){ path.addFirst(cur); cur=parent[cur.y][cur.x]; }
        return path;
    }

    private boolean inBounds(int x,int y){ return x>=0 && x<COLS && y>=0 && y<ROWS; }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2=(Graphics2D) g;
        g2.setColor(Color.BLACK);
        g2.fillRect(0,0,getWidth(),getHeight());

        int offsetY=10;
        for(int r=0;r<ROWS;r++)
            for(int c=0;c<COLS;c++){
                int x=c*TILE+10, y=r*TILE+offsetY;
                if(grid[r][c]==0){ g2.setColor(new Color(30,30,60)); g2.fillRoundRect(x,y,TILE,TILE,8,8);}
                else { g2.setColor(new Color(245,245,250,30)); g2.fillRoundRect(x,y,TILE,TILE,8,8); if(grid[r][c]==2){ g2.setColor(new Color(255,205,0)); int s=TILE/6; g2.fillOval(x+TILE/2-s/2,y+TILE/2-s/2,s,s);}}
            }

        // Draw Pac-Man
        g2.setColor(new Color(255,215,0));
        int px=pac.x*TILE+10, py=pac.y*TILE+offsetY;
        g2.fillOval(px+4,py+4,TILE-8,TILE-8);

        // Draw ghosts
        Color[] ghostColors={Color.RED,Color.CYAN};
        for(int i=0;i<ghosts.length;i++){
            Point gPoint=ghosts[i];
            int gx=gPoint.x*TILE+10, gy=gPoint.y*TILE+offsetY;
            g2.setColor(ghostColors[i]);
            g2.fillOval(gx+4,gy+4,TILE-8,TILE-8);
        }

        // Score display
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif",Font.BOLD,14));
        g2.drawString("Score: "+score+" / "+pelletsTotal, 380, PANEL_H-30);
        g2.drawString("Mode: "+(autoMode?"Auto (BFS)":"Manual"), 520, PANEL_H-30);

        if(!running){
            g2.setFont(new Font("SansSerif",Font.PLAIN,13));
            g2.setColor(new Color(255,255,255,180));
            g2.drawString("Press Start. Arrow keys for manual. Toggle Auto for AI mode.",10,PANEL_H-10);
        }
    }

    @Override
    public void keyPressed(KeyEvent e){
        if(!running || autoMode) return;
        int code=e.getKeyCode();
        Point candidate=new Point(pac);
        if(code==KeyEvent.VK_LEFT) candidate.translate(-1,0);
        else if(code==KeyEvent.VK_RIGHT) candidate.translate(1,0);
        else if(code==KeyEvent.VK_UP) candidate.translate(0,-1);
        else if(code==KeyEvent.VK_DOWN) candidate.translate(0,1);
        else return;

        if(inBounds(candidate.x,candidate.y)&&grid[candidate.y][candidate.x]!=0)
            dir.setLocation(candidate.x-pac.x,candidate.y-pac.y);
    }
    @Override public void keyReleased(KeyEvent e){}
    @Override public void keyTyped(KeyEvent e){}
}
