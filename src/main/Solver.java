package src.main;

import java.util.Scanner;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;

public class Solver {
    private Item[] itemsList;
    private Node[] nodesList; 
    private int[] solution; 
    private PrintWriter output;
    private final String OUTPUTFILEPATH = "data/solution.txt";

    private int maxSolutions;
    private int solutionCount;

    public static void main(String[] args) {
        String inputFilePath = "data/exactCover.txt";
        try {
            Solver solver = new Solver();
            solver.readInput(inputFilePath);
            solver.solve(10);
        } catch (FileNotFoundException e) {
			System.err.println(e.getMessage());
        }
    }

    /**
     * Initializes a Solver instance. 
     */
    public Solver() {
    
    }

    /**
     * Reads in a txt file containing a properly formatted exact cover problem and sets up U and F appropriately
     * @param inputFilePath
     * @throws FileNotFoundException
     */
    public void readInput(String inputFilePath) throws FileNotFoundException {
        File f = new File(inputFilePath);
        Scanner scanner = new Scanner(f);

        String line = scanner.nextLine().trim();
        String[] universe = line.split("\\s+");
        int n = universe.length + 1;
        itemsList = new Item[n];
        nodesList = new Node[n];

        itemsList[0] = new Item(null, n - 1, 1);
        nodesList[0] = new Node(0, 0, 0);

        for (int i = 1; i < n; i++) {
            itemsList[i] = new Item(universe[i - 1], i - 1, (i + 1) % n);
            Node header = new Node(0, i, i);
            addNode(i, header);
        }
        int ind = n;
        addNode(ind, new Node(-1, -1, -1));
        ind++;
        while (scanner.hasNextLine()) {
            line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] options = line.split("\\s+");
            int start = ind;
            for (String c : options) {
                int header = -1;
                for (int j = 1; j < itemsList.length; j++) {
                    if (itemsList[j].name.equals(c)) {
                        header = j;
                        break;
                    }
                }
                Node opt = new Node();
                addNode(ind, opt);
                opt.top = header;
                int p = header;
                while (nodesList[p].down != header) {
                    p = nodesList[p].down;
                }
                opt.up = p;
                opt.down = header;
                nodesList[p].down = ind;
                nodesList[header].up = ind;
                nodesList[header].top++;
                ind++;
            }
            Node spacer = new Node(-1, start, -1);
            addNode(ind, spacer);
            nodesList[start-1].down = ind-1;
            ind++;
        }
        scanner.close();
        nodesList = truncate(ind, nodesList);
    }
	/**
     * Solves the exact cover problem and writes the covers to designated output file
	 * @param maxSolutions - number of covers written to output file, if negative it writes all covers
	 */
    public void solve(int maxSolutions) {
        this.maxSolutions = maxSolutions;
        this.solutionCount = 0;
        this.solution = new int[itemsList.length];
        try {
            output = new PrintWriter(OUTPUTFILEPATH);
            findCovers(0);
            output.close();
        } catch (FileNotFoundException e) {
            System.err.println(e.getMessage());
        }
    }

    /**
     * Solves the exact cover problem and writes all covers to designated output file
     * @param level - the depth of the recursion
     */
    private void findCovers(int level) {
        if (maxSolutions >= 0 && solutionCount >= maxSolutions) return;

        if (itemsList[0].right == 0) {
            solutionCount++;
            outputSolution(level);
            return;
        }

        int item = mrv();
        if (nodesList[item].top == 0) return;

        cover(item);

        for (int p = nodesList[item].down; p != item; p = nodesList[p].down) {
            solution[level] = p;

            int q = p;
            while (q > 0 && !nodesList[q].isSpacer()) q--;
            int spacer = q;

            q = spacer + 1;
            while (q < nodesList.length && !nodesList[q].isSpacer()) {
                int j = nodesList[q].top;
                if (j != item) cover(j);
                q++;
            }

            findCovers(level + 1);

            q--;
            while (q > spacer) {
                int j = nodesList[q].top;
                if (j != item) uncover(j);
                q--;
            }
        }
        uncover(item);
    }
    
    /**
     * @return the index of an uncovered Item in U with the minimum number of options
     */
    public int mrv() {
        int min = Integer.MAX_VALUE;
        int item = 1;
        for (int i = itemsList[0].right; i != 0; i = itemsList[i].right) {
            if (nodesList[i].top < min) {
                min = nodesList[i].top;
                item = i;
            }
        }
        return item;
    }

    /**
     * Hides all options that contain the item, then removes the item from U
     * (note because the item is removed it doesn't affect nodes in the item's vertical list)
     * @param item - index of the item to be covered
     */
    public void cover(int item) {
        int p = nodesList[item].down;
        while (p != item) { // Follow up note, basically we never hide(item)
            hide(p);
            p = nodesList[p].down;
        }
        itemDelete(item);
    }

    /**
     * Restores the item back into U, then unhides all options that contain the item
     * (similar to cover, the nodes in the item's vertical list are unchanged)
     * @param item - index of the item to be uncovered
     */
    public void uncover(int item) {
        itemInsert(item);
        int p = nodesList[item].up;
        while (p != item) { // Follow up note, basically we never unhide(item)
            unhide(p);
            p = nodesList[p].up;
        }
    }

    /**
     * Removes all nodes associated with node p from their respective vertical lists 
     * (consequently reducing the length associated with the item node) 
     * Note that it doesn't remove p from its vertical list as a consequence of how cover is implemented
     * @param p - index of the OptionNode to hide
     */
    public void hide(int p) {
        int q = p + 1;
        while (q != p) {
            if (nodesList[q].isSpacer()) {
                q = nodesList[q].up;
            } else {
                delete(q);
                q++;
            }
        }
    }

    /**
     * Inserts back all nodes associated with node p from their respective vertical lists 
     * (consequently increasing the length associated with the item node) 
     * Note that the node at index p is unchanged
     * @param p - index of the OptionNode to unhide
     */
    public void unhide(int p) {
        int q = p - 1;
        while (q != p) {
            if (nodesList[q].isSpacer()) {
                q = nodesList[q].down;
            } else {
                insert(q);
                q--;
            }
        }
    }

	/**
	 * Removes the item from its horizontal doubly linked list
	 * @param item
	 */
    public void itemDelete(int item) {
        int l = itemsList[item].left;
        int r = itemsList[item].right;
        itemsList[l].right = r;
        itemsList[r].left = l;
    }

	/**
	 * Inserts the item back into its horizontal doubly linked list (undoes the effect of itemDelete)
	 * @param item
	 */
    public void itemInsert(int item) {
        int l = itemsList[item].left, r = itemsList[item].right;
        itemsList[r].left = itemsList[l].right = item;
    }

	/**
	 * Deletes the OptionNode from its vertical doubly linked list, 
	 * subsequently decrementing the number of options in its ItemHeaderNode
	 * @param node
	 */
    public void delete(int node) {
        int x = nodesList[node].top;
        int u = nodesList[node].up;
        int d = nodesList[node].down;
        nodesList[u].down = d;
        nodesList[d].up = u;
        nodesList[x].top--;
    }

	/**
	 * Inserts the OptionNode back into its vertical doubly linked list,
	 * subsequently incrementing the number of options in its ItemHeaderNode
	 * @param node
	 */
    public void insert(int node) {
        int x = nodesList[node].top;
        int u = nodesList[node].up;
        int d = nodesList[node].down;
        nodesList[u].down = node;
        nodesList[d].up = node;
        nodesList[x].top++;
    }

    /**
     * Writes formatted solution to designated output file
     * @param level - number of options in current solution
     */
    public void outputSolution(int level) {
        output.println("Solution #" + solutionCount);
        for (int i = 0; i < level; i++) {
            int p = solution[i]; int q = p;
            while (!nodesList[q - 1].isSpacer()) { 
                q--;
            }
            while (!nodesList[q].isSpacer()) {
                output.print(itemsList[nodesList[q].top].name + " ");
                q++; }
            output.println(); 
        }
    }

    private Node[] resize(Node[] arr) {
        Node[] twoTimes  = new Node[arr.length * 2];
        for (int i = 0; i < arr.length; i++) {
            twoTimes[i] = arr[i];
        }
        return twoTimes;
    }

    private void addNode(int ind, Node node){
        if (ind >= nodesList.length){
            nodesList = resize(nodesList);
        }
        nodesList[ind] = node;
    }

    private Node[] truncate(int ind, Node[] arr){
        Node[] trun = new Node[ind];
        for (int i = 0; i < ind; i++){
            trun[i] = arr[i];
        }
        return trun;
    }

}