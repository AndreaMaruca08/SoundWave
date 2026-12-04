package sound.audioRendering;

import nv.core.NvContext;
import nv.core.components.NvComp;
import nv.core.graphic.NvGraphic;
import nv.core.io.AudioManager;
import nv.core.io.KeyboardListener;
import nv.utils.NvTextField;
import nv.utils.shapes.dynamic.NvLabel;
import sound.Microphone;
import sound.audioRendering.blackhole.BlackHoleRenderer;
import sound.audioRendering.constellation.StarRendering;
import sound.audioRendering.galaxy.GalaxyRendering;
import sound.audioRendering.game.GameView;
import sound.audioRendering.liquid.LiquidMetalRenderer;
import sound.audioRendering.nebula.NebulaRenderer;
import sound.audioRendering.pond.PondRendering;
import sound.audioRendering.waveView.WaveRenderer;
import sound.decoding.DecodeManager;

import java.awt.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class WavePlayer extends NvComp {

    private int DISPLAY_SAMPLES = 2048;
    private final Microphone mic;
    private final NvComp displayArea;

    private final HudLabel title;
    private final HudLabel durationLabel;
    private HudLabel speedLabel;
    private final List<TitleButton> titles;
    private final List<NvLabel> categoryLabels;
    private final List<List<TitleButton>> columnButtons;
    private NvTextField searchField;
    private String lastSearchQuery = "";

    private final String[] filePaths;
    private AudioRenderer[] renderers;
    private int currentRenderer = 0;

    private final KeyboardListener keyboardListener;
    private float currentSpeed = 1;

    private int current = 0;

    private boolean going = false;
    private boolean error = false;

    private int pausedTime = 0;

    private int maxDurationMs;
    private int currentVolume = 100;

    public short[] waveBuffer = new short[DISPLAY_SAMPLES];

    @SuppressWarnings("unused")
    public WavePlayer(
            int x,
            int y,
            int w,
            int h,
            Microphone microphone,
            KeyboardListener listener
    ) {
        super(x, y, w, h);
        this.displayArea = createDisplayArea(x, y, w, h);
        this.mic = microphone;
        this.filePaths = new String[]{};
        this.maxDurationMs = 0;
        this.titles = new java.util.ArrayList<>();
        this.categoryLabels = new java.util.ArrayList<>();
        this.columnButtons = new java.util.ArrayList<>();
        this.title = new HudLabel(30, 30);
        this.durationLabel = new HudLabel(100,0);
        this.keyboardListener = listener;
        durationLabel.changeText("");
        title.setHUD(true);
        title.setRgb(1,1,1);
        title.changeText("Microphone");
        addChild(title);
    }

    public WavePlayer(
            int x,
            int y,
            int w,
            int h,
            String[] filePaths,
            KeyboardListener keyboardListener
    ) {
        this(x, y, w, h, List.of(new AudioCategory("audio_files", List.of(filePaths))), keyboardListener);
    }

    public WavePlayer(
            int x,
            int y,
            int w,
            int h,
            List<AudioCategory> categories,
            KeyboardListener keyboardListener
    ) {
        super(x, y, w, h);
        this.displayArea = createDisplayArea(x, y, w, h);
        this.categoryLabels = new java.util.ArrayList<>();
        this.titles = new java.util.ArrayList<>();
        this.columnButtons = new java.util.ArrayList<>();

        // Raccogliamo tutti i filePaths mantenendo l'indice globale
        List<String> allFiles = new java.util.ArrayList<>();
        for (AudioCategory cat : categories) {
            allFiles.addAll(cat.filePaths());
        }

        if(allFiles.isEmpty()){
            error = true;
            this.filePaths = new String[]{};
            this.maxDurationMs = 0;

            this.title = new HudLabel(30, 30);
            this.durationLabel = new HudLabel(100,0);
            durationLabel.changeText("");
            mic = null;
            this.keyboardListener = keyboardListener;
            return;
        }
        NvContext.getInstance().getCurrentPage().addChild(this);

        this.filePaths = allFiles.toArray(new String[0]);

        int colWidth = 1000;
        int colGap = 50;
        int baseColX = -1100;
        int buttonHeight = 80;
        int buttonGap = 20; // 80 + 20 = 100 step verticale
        int searchFieldHeight = 45;
        int headerHeight = 60;

        // Campo di ricerca in cima alla prima colonna (audio_files)
        searchField = new NvTextField(baseColX, 0, colWidth, searchFieldHeight, new Color(40, 40, 45), Color.WHITE);
        addChild(searchField);

        int globalIndex = 0;
        for (int col = 0; col < categories.size(); col++) {
            AudioCategory cat = categories.get(col);
            int colX = baseColX - col * (colWidth + colGap);
            List<TitleButton> colBtnList = new java.util.ArrayList<>();

            // Nome della directory: se col == 0 si trova sotto il campo di ricerca, altrimenti a y = 0
            int headerY = (col == 0) ? (searchFieldHeight + 15) : 0;
            NvLabel catHeader = new NvLabel(colX, headerY);
            catHeader.setRgb(0.4f, 0.8f, 1f); // colore evidenziato per directory
            catHeader.changeText("[" + cat.name() + "]");
            categoryLabels.add(catHeader);
            addChild(catHeader);

            int startY = headerY + headerHeight;
            for (int row = 0; row < cat.filePaths().size(); row++) {
                String path = cat.filePaths().get(row);
                int btnY = startY + row * (buttonHeight + buttonGap);
                TitleButton tb = new TitleButton(colX, btnY, colWidth, buttonHeight, path, globalIndex, this);
                tb.setW(colWidth);
                tb.setTitle((globalIndex + 1) + ". " + sanitize(path, 40));
                titles.add(tb);
                colBtnList.add(tb);
                addChild(tb);
                globalIndex++;
            }
            columnButtons.add(colBtnList);
        }

        var samples = DecodeManager.decode(filePaths[0]);

        AudioManager.loadExternal(filePaths[0]);
        AudioManager.setVolumeExternal(filePaths[0], currentVolume);

        this.keyboardListener = keyboardListener;
        this.waveBuffer = samples;
        this.maxDurationMs = AudioManager.getDurationExternal(filePaths[0]);
        this.DISPLAY_SAMPLES = samples.length;
        this.title = new HudLabel(30, 30);
        this.durationLabel = new HudLabel(w, 30);
        durationLabel.changeText(getFormattedDuration());
        durationLabel.setRgb(1,1,1);
        title.setRgb(1,1,1);
        var p = filePaths[0];
        title.changeText(sanitize(p, 50) + " | samples: " + DISPLAY_SAMPLES);
        addChild(title);
        addChild(durationLabel);
        this.mic = null;
        init();

        int left = Math.min(x, baseColX - (categories.size() - 1) * (colWidth + colGap));
        int right = Math.max(x + w, baseColX + colWidth);
        int top = Math.min(y, 0);
        int bottom = Math.max(y + h, searchFieldHeight + 15 + headerHeight);
        for (List<TitleButton> column : columnButtons) {
            for (TitleButton button : column) {
                bottom = Math.max(bottom, (int) (button.getY() + button.getH()));
            }
        }
        setX(left);
        setY(top);
        setW(right - left);
        setH(bottom - top);
    }

    private static NvComp createDisplayArea(int x, int y, int w, int h) {
        return new NvComp(x, y, w, h) {
            @Override
            public void update(float dt) {}

            @Override
            public void drawIntern(NvGraphic g) {}
        };
    }

    private String sanitize(String p, int amount){
        var sani = p.substring(p.lastIndexOf("/")+1, p.lastIndexOf("."));
        return sani.length() > amount ? sani.substring(0, amount-3) + "..." : sani;
    }

    private String getFormattedDuration(){
        int secs = maxDurationMs / 1000;
        int currSecs = (int) (currentTime / 1000);

        int currMin = currSecs / 60;
        int min = secs / 60;

        return currMin + ":" + String.format("%02d", currSecs % 60) + "/"
                + min + ":" + String.format("%02d", secs % 60);
    }

    public void next(){
        stopAndResetSpeed();
        current++;
        if(current > filePaths.length - 1){
            current = 0;
        }
        reset();
    }

    public void setTo(int index){
        stopAndResetSpeed();
        current = index;
        reset();
    }

    public void previous(){
        stopAndResetSpeed();
        current--;
        if(current < 0){
            current = filePaths.length - 1;
        }
        reset();
    }

    private void stopAndResetSpeed(){
        AudioManager.stopExternal(filePaths[current]);
        AudioManager.setSpeedExternal(filePaths[current], 1);
        currentSpeed = 1;
        speedLabel.changeText("Speed: 1,0x");

    }
    private void reset(){
        if(currentTime == 0)
            going = false;
        currentTime = 0;
        var p = filePaths[current];
        var newSamples = DecodeManager.decode(p);
        DISPLAY_SAMPLES = newSamples.length;
        title.changeText(sanitize(p, 50) + " | samples: " + DISPLAY_SAMPLES);
        AudioManager.loadExternal(filePaths[current]);
        AudioManager.setVolumeExternal(filePaths[current], currentVolume);
        this.maxDurationMs = AudioManager.getDurationExternal(filePaths[current]);
        waveBuffer = newSamples;
        renderers[currentRenderer].reload(waveBuffer);
        if(renderers[currentRenderer] instanceof KeyboardListener key){
            NvContext.getInstance().setKeyboardFocus(key);
        }else{
            NvContext.getInstance().setKeyboardFocus(keyboardListener);
        }
    }

    private int cX = 0;

    private int nextPosition(){
        return cX += (int)(getW()*0.035f);
    }

    private float currentTime = 0;

    private void init(){
        var size = (int)(getW()*0.030f);

        renderers = new AudioRenderer[]{
                new WaveRenderer(new Color(100,255,100), getH(), getW()),
                new PondRendering(this),
                new StarRendering(this),
                new NebulaRenderer(this),
                new LiquidMetalRenderer(),
                new BlackHoleRenderer(this),
                new GalaxyRendering(this),
                new GameView()
        };

        renderers[currentRenderer].reload(waveBuffer);
        AtomicBoolean paused = new AtomicBoolean(true);
        var pause = new PlayButton(nextPosition(), (int) (getH()*0.9f),size,size, Color.DARK_GRAY," ||");
        pause.setAction(() -> {
            paused.set(!paused.get());

            if(paused.get()){
                pausedTime = (int) currentTime;
                AudioManager.stopExternal(filePaths[current]);
                pause.setDisplay("||");
                pause.markDirty();
                going = false;
                renderers[currentRenderer].stop();
            }else{
                AudioManager.playLoopExternal(filePaths[current]);
                AudioManager.skipExternal(filePaths[current], pausedTime);
                pause.setDisplay("GO");
                pause.markDirty();
                going = true;
                renderers[currentRenderer].start();

            }
        });

        var y = (int) (getH()*0.9f);
        var skipBack = new PlayButton(0, y,size,size, Color.DARK_GRAY,"<<5");
        skipBack.setAction(() -> {
            currentTime -= 5000;
            AudioManager.skipExternal(filePaths[current], (int) currentTime);
        });
        var skipForward = new PlayButton(nextPosition(), y,size,size, Color.DARK_GRAY,"5>>");
        skipForward.setAction(() -> {
            currentTime += 5000;
            AudioManager.skipExternal(filePaths[current], (int) currentTime);
        });
        var reset = new PlayButton(nextPosition(), y,size,size, Color.DARK_GRAY,"R");
        reset.setAction(() -> {
            currentTime = 0;
            AudioManager.skipExternal(filePaths[current], 0);
        });
        nextPosition();
        addChild(reset);

        NvLabel volume = new NvLabel(nextPosition(), y);
        volume.changeText("Vol: " + currentVolume);
        volume.setRgb(1,1,1);

        nextPosition();

        var minusVolume = new PlayButton(nextPosition(), y,size,size, Color.DARK_GRAY," -");
        minusVolume.setAction(() -> {
            currentVolume -= 5;
            if(currentVolume < 0)
                currentVolume = 0;
            AudioManager.setVolumeExternal(filePaths[current], currentVolume);
            volume.changeText("Vol: " + currentVolume);
            markDirty();
        });
        var plusVolume = new PlayButton(nextPosition(), y,size,size, Color.DARK_GRAY," +");
        plusVolume.setAction(() -> {
            currentVolume += 5;
            if(currentVolume > 100)
                currentVolume = 100;
            AudioManager.setVolumeExternal(filePaths[current], currentVolume);
            volume.changeText("Vol: " + currentVolume);
            markDirty();
        });

        var previousSound = new PlayButton(nextPosition(), y,size*2,size, Color.CYAN.darker().darker(), "Previous");
        previousSound.setAction(this::previous);
        nextPosition();
        var nextSound = new PlayButton(nextPosition(), y,size*2,size, Color.CYAN.darker().darker(), " Next");
        nextSound.setAction(this::next);


        speedLabel = new HudLabel(30,100);
        speedLabel.setRgb(1,1,1);
        speedLabel.changeText("Speed: 1.0x");

        nextPosition();

        var slow = new PlayButton(nextPosition(), y,size*2,size, Color.DARK_GRAY," Slower");
        slow.setAction(() -> {
            currentSpeed -= 0.05f;
            if(currentSpeed < 0.05f)
                currentSpeed = 0.05f;

            speedLabel.changeText("Speed: " + String.format("%.2f", currentSpeed) + "x");
            AudioManager.setSpeedExternal(filePaths[current], currentSpeed);
        });
        nextPosition();
        var fast = new PlayButton(nextPosition(), y,size*2,size, Color.DARK_GRAY," Faster");
        fast.setAction(() -> {
            currentSpeed += 0.05f;
            if(currentSpeed > 29f){
                currentSpeed = 29f;
            }
            speedLabel.changeText("Speed: " + String.format("%.2f", currentSpeed) + "x");
            AudioManager.setSpeedExternal(filePaths[current], currentSpeed);
        });

        nextPosition();


        var previousRenderer = new PlayButton(nextPosition(), y,size*3,size, Color.DARK_GRAY," Prev graph");
        previousRenderer.setAction(() -> {
            renderers[currentRenderer].stop();
            currentRenderer--;
            if(currentRenderer < 0){
                currentRenderer = renderers.length - 1;
            }
            renderers[currentRenderer].start();

            reset();
        });
        nextPosition();
        nextPosition();

        var nextRenderer = new PlayButton(nextPosition(), y,size*3,size, Color.DARK_GRAY," Next graph");
        nextRenderer.setAction(() -> {
            renderers[currentRenderer].stop();
            currentRenderer++;
            if(currentRenderer > renderers.length - 1){
                currentRenderer = 0;
            }
            renderers[currentRenderer].start();
            reset();
        });


        addChild(previousRenderer);
        addChild(nextRenderer);
        addChild(speedLabel);
        addChild(nextSound);
        addChild(previousSound);
        addChild(pause);
        addChild(skipBack);
        addChild(skipForward);
        addChild(plusVolume);
        addChild(minusVolume);
        addChild(volume);
        addChild(slow);
        addChild(fast);
    }

    @Override
    public void update(float dt) {
        if(error)
            return;

        if (searchField != null) {
            String currentSearch = searchField.getText();
            if (!currentSearch.equals(lastSearchQuery)) {
                lastSearchQuery = currentSearch;
                filterSongs(currentSearch);
            }
        }

        if(mic != null){
            mic.copyLatest(waveBuffer);
            markDirty();
        }else{
            var percentage = AudioManager.getCurrentPercentageExternal(filePaths[current]);
            currentTime = percentage * maxDurationMs / 100;
            if(going){
                durationLabel.changeText(getFormattedDuration());
                if(renderers[currentRenderer] instanceof LineUser line)
                    line.updateLine(percentage);
            }
        }
    }

    private void filterSongs(String query) {
        String cleanQuery = query == null ? "" : query.trim().toLowerCase();
        int buttonHeight = 80;
        int buttonGap = 20;
        int searchFieldHeight = 45;
        int headerHeight = 60;

        for (int col = 0; col < columnButtons.size(); col++) {
            List<TitleButton> colButtons = columnButtons.get(col);
            int headerY = (col == 0) ? (searchFieldHeight + 15) : 0;
            int startY = headerY + headerHeight;

            int visibleRow = 0;
            for (TitleButton tb : colButtons) {
                String songName = sanitize(tb.getFullPath(), 200).toLowerCase();
                boolean matches = cleanQuery.isEmpty() || songName.contains(cleanQuery);
                if (matches) {
                    tb.setVisible(true);
                    int btnY = startY + visibleRow * (buttonHeight + buttonGap);
                    tb.setY(btnY);
                    visibleRow++;
                } else {
                    tb.setVisible(false);
                }
            }
        }
        markDirty();
    }


    @Override
    public void drawIntern(NvGraphic g) {
        if(error){
            g.drawRect(0,0,2000,1000,0,0,0);
            g.setRGB(1,1,1);
            g.drawText("Error: empty directory /audio_files, use .wav .mp3 .ogg", 150,500);
            return;
        }


        g.setComponent(displayArea);
        renderers[currentRenderer].render(g, waveBuffer, displayArea.getW(), displayArea.getH()*0.8f, currentTime);
    }
}