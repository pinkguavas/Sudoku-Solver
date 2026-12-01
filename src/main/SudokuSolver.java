package src.main;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.Scanner;

public class SudokuSolver extends Solver {
    private Scanner scanner;
    private PrintWriter coverInput;
    private static final String SUDOKU_INPUT_PATH =  "data/sudoku.txt";
    private static final String EXACT_COVER_INPUT_PATH = "data/exactCover.txt";
    private static final String EXACT_COVER_OUTPUT_PATH = "data/solution.txt";

    /**
     * Runs the Sudoku Solver, used in SudokuGUI.java
     * @param args
     */
    public static void main(String[] args) {
        try {
            SudokuSolver solver = new SudokuSolver();
            solver.parseSudoku();
            solver.readInput(EXACT_COVER_INPUT_PATH);
            solver.solve(10);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }

    /**
     * Reduces an instance of sudoku found in data/sudoku.txt into
     * an exactCover instance and writes it to data/exactCover.txt
     * 
     * ASSUMPTIONS: input file is composed of 9 lines, where each line 
     * is composed of 9 characters that are either digits
     * or '.' to indicate a cell that isn't filled in 
     * @throws FileNotFoundException
     */
    public void parseSudoku() throws FileNotFoundException {
        scanner = new Scanner(new File(SUDOKU_INPUT_PATH));
        coverInput = new PrintWriter(EXACT_COVER_INPUT_PATH);

        for (int x = 0; x < 9; x++) {
            for (int y = 0; y < 9; y++) {
                coverInput.print(String.format("p%02d%02d ", x, y));
            }
        }

        for (int x = 0; x < 9; x++) {
            for (int k = 1; k <= 9; k++) {
                coverInput.print(String.format("r%02d%d ", x, k));
            }
        }

        for (int y = 0; y < 9; y++) {
            for (int k = 1; k <= 9; k++) {
                coverInput.print(String.format("c%02d%d ", y, k));
            }
        }

        for (int z = 0; z < 9; z++) {
            for (int k = 1; k <= 9; k++) {
                coverInput.print(String.format("b%02d%d ", z, k));
            }
        }

        coverInput.println();

        for (int x = 0; x < 9; x++) {
            String line = scanner.nextLine();
            for (int y = 0; y < 9; y++) {
                char ch = line.charAt(y);
                if (ch == '.') {
                    for (int k = 1; k <= 9; k++) {
                        writeOption(coverInput, x, y, k);
                    }
                } else {
                    int k = ch - '0';
                    writeOption(coverInput, x, y, k);
                }
            }
        }

        scanner.close();
        coverInput.close();
    }

    private void writeOption(PrintWriter coverInput, int x, int y, int k) {
        int z = 3 * (x / 3) + (y / 3);
        coverInput.println(
            String.format("p%02d%02d r%02d%d c%02d%d b%02d%d", x, y, x, k, y, k, z, k)
        );
    }

    /**
     * @return an array representing the amount of solutions found from exactCover where each board is 81 digits
     * @throws FileNotFoundException
     */
    public String[] extractSudokuSolutions() throws FileNotFoundException {
        scanner = new Scanner(new File(EXACT_COVER_OUTPUT_PATH));
        String[] results = new String[100];
        int solutionIndex = 0;
        char[][] board = new char[9][9];

        while (scanner.hasNext()) {
            String token = scanner.next();
            if (token.startsWith("Solution")) {
                board = new char[9][9];
                continue;
            }
            if (token.charAt(0) == 'p') {
                int x = Integer.parseInt(token.substring(1, 3));
                int y = Integer.parseInt(token.substring(3, 5));
                String next = scanner.next();
                int k = Integer.parseInt(next.substring(next.length() - 1));
                board[x][y] = (char) ('0' + k);
            }
            if (!scanner.hasNext() || scanner.hasNext("Solution.*")) {
                StringBuilder sb = new StringBuilder(81);
                for (int i = 0; i < 9; i++) {
                    for (int j = 0; j < 9; j++) {
                        sb.append(board[i][j]);
                    }
                }
                results[solutionIndex++] = sb.toString();
            }
        }
        scanner.close();
        String[] trimmed = new String[solutionIndex];
        System.arraycopy(results, 0, trimmed, 0, solutionIndex);
        return trimmed;
    }
}
