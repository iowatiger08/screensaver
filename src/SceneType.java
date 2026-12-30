import java.util.function.Supplier;

/**
 * Registry of every available module. Each screen builds its own fresh {@link
 * Scene} instances from these factories, so per-window state never collides.
 */
public enum SceneType {

    MATRIX("The Matrix", MatrixScene::new),
    FLYING_TOASTERS("Flying Toasters", FlyingToastersScene::new),
    STARFIELD("Warp Starfield", StarfieldScene::new),
    MYSTIFY("Mystify", MystifyScene::new),
    FISH_TANK("Fish Tank 3D", FishTankScene::new),
    SPOTLIGHT("Spotlight", SpotlightScene::new),
    MOWIN_MAN("Mowin' Man", MowinManScene::new);

    private final String displayName;
    private final Supplier<Scene> factory;

    SceneType(String displayName, Supplier<Scene> factory) {
        this.displayName = displayName;
        this.factory = factory;
    }

    public String displayName() {
        return displayName;
    }

    public Scene create() {
        return factory.get();
    }
}
