package org.markscitygen.lib.common;

public final class AccelerationGrid<Cell> {
    public final int cellPadding;
    public final double cellSize;
    public final Vec2 bounds;
    public final int rows;
    public final int cols;

    private final Object[] cells;
    private final double coordToCellIndex;

    public AccelerationGrid(Vec2 bounds, double cellSize, int cellPadding) {
        if (!Double.isFinite(cellSize) || cellSize <= 0.0) {
            throw new IllegalArgumentException("cellSize must be positive");
        }

        if (cellPadding < 0) {
            throw new IllegalArgumentException("cellPadding must be non-negative");
        }

        this.bounds = bounds;
        this.cellPadding = cellPadding;
        this.cellSize = cellSize;
        this.coordToCellIndex = 1.0 / cellSize;

        this.rows = (int) Math.ceil(bounds.y * coordToCellIndex) + 2 * cellPadding;
        this.cols = (int) Math.ceil(bounds.x * coordToCellIndex) + 2 * cellPadding;

        this.cells = new Object[rows * cols];
    }

    public int getRow(double y) {
        var row = (int) Math.floor(y * coordToCellIndex) + cellPadding;

        if (row < 0 || row >= rows) {
            throw new IllegalArgumentException("y is out of bounds: " + y);
        }

        return row;
    }

    public int getCol(double x) {
        var col = (int) Math.floor(x * coordToCellIndex) + cellPadding;

        if (col < 0 || col >= cols) {
            throw new IllegalArgumentException("x is out of bounds: " + x);
        }

        return col;
    }

    /// @return null if the cell is empty, otherwise the cell value.
    @SuppressWarnings("unchecked")
    public Cell getCell(int row, int col) {
        return (Cell) cells[row * cols + col];
    }

    /// Sets the cell value at the given row and column.
    /// @param value If null, the cell is cleared.
    public void setCell(int row, int col, Cell value) {
        cells[row * cols + col] = value;
    }

    /// @return null if the cell is empty, otherwise the cell value.
    public Cell getCell(double x, double y) {
        return getCell(getRow(y), getCol(x));
    }

    /// Sets the cell value at the given coordinates.
    /// @param value If null, the cell is cleared.
    public void setCell(double x, double y, Cell value) {
        setCell(getRow(y), getCol(x), value);
    }
}
