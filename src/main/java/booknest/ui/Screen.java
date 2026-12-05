package booknest.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class of every page (template method): a header with the use case and actor,
 * the SSD system events as a step strip, a message banner and the page content.
 * Subclasses only build their content and call controller methods.
 */
public abstract class Screen {

    protected final Banner banner = new Banner();
    private final List<Label> stepLabels = new ArrayList<>();
    private Node view;
    protected DashboardShell shell;

    /** Page title, e.g. "Issue Book". */
    protected abstract String title();

    protected abstract String subtitle();

    /** e.g. "UC-4 · Librarian"; empty for pages that are not a use case. */
    protected abstract String useCaseTag();

    /** The SSD system events of the use case, in order (each one is a button on the page). */
    protected abstract String[] ssdEvents();

    protected abstract Node buildContent();

    public String getTitle() {
        return title();
    }

    void attach(DashboardShell shell) {
        this.shell = shell;
    }

    public final Node view() {
        if (view == null) {
            view = build();
        }
        return view;
    }

    private Node build() {
        VBox page = new VBox();
        page.getStyleClass().add("page");

        VBox titles = new VBox(3, Ui.h1(title()), Ui.muted(subtitle()));
        HBox header = new HBox(16, titles, Ui.spacer());
        header.setAlignment(Pos.TOP_LEFT);
        if (!useCaseTag().isEmpty()) {
            Label tag = new Label(useCaseTag());
            tag.getStyleClass().add("actor-chip");
            header.getChildren().add(tag);
        }
        page.getChildren().add(header);

        String[] events = ssdEvents();
        if (events.length > 0) {
            FlowPane strip = new FlowPane(8, 6);
            strip.getStyleClass().add("ssd-strip");
            Label ssd = new Label("SSD events");
            ssd.getStyleClass().add("field-label");
            ssd.setMinWidth(Region.USE_PREF_SIZE);
            strip.getChildren().add(ssd);
            for (int i = 0; i < events.length; i++) {
                if (i > 0) {
                    strip.getChildren().add(Ui.label("›", "ssd-arrow"));
                }
                Label step = new Label((i + 1) + "  " + events[i]);
                step.getStyleClass().add("ssd-step");
                step.setMinWidth(Region.USE_PREF_SIZE);
                stepLabels.add(step);
                strip.getChildren().add(step);
            }
            page.getChildren().add(strip);
            markStep(0);
        }
        page.getChildren().add(banner);
        page.getChildren().add(buildContent());

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    /** Highlights the SSD event the user is on; earlier events are shown as done. */
    protected void markStep(int index) {
        for (int i = 0; i < stepLabels.size(); i++) {
            Label l = stepLabels.get(i);
            l.getStyleClass().removeAll("active", "done");
            if (i < index) {
                l.getStyleClass().add("done");
            } else if (i == index) {
                l.getStyleClass().add("active");
            }
        }
    }

    /** Runs a handler; any exception becomes a friendly message in this page's banner. */
    protected boolean run(Ui.UiAction action) {
        return Ui.runSafely(banner, action);
    }

    /** Called when the page is shown again (optional refresh). */
    protected void onShow() {
    }
}
