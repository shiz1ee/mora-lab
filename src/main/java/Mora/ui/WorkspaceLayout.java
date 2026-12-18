package Mora.ui;

public class WorkspaceLayout {

    private int leftWidth;
    private int rightWidth;
    private int statusHeight;

    private int viewportHeight;
    private int viewportWidth;

    public void update(int width, int height) {
        leftWidth = Math.max(
                145,
                Math.min(210, Math.round(width * 0.16f))
        );

        rightWidth = Math.max(
                220,
                Math.min(300, Math.round(width * 0.22f))
        );

        statusHeight = 34;

        viewportWidth = Math.max(
                1,
                width - leftWidth - rightWidth
        );

        viewportHeight = Math.max(
                1,
                height - statusHeight
        );
    }

    public int getLeftWidth() {
        return leftWidth;
    }

    public int getRightWidth() {
        return rightWidth;
    }

    public int getStatusHeight() {
        return statusHeight;
    }

    public int getViewportHeight(){
        return viewportHeight;
    }

    public int getViewportWidth() {
        return viewportWidth;
    }
}
