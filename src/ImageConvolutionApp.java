import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import javax.swing.*;
import javax.swing.text.DefaultStyledDocument;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * ImageConvolutionApp
 * * Main class for the Convolution Research Tool.
 * Implements a Swing-based GUI for applying convolution matrices (kernels) to images,
 * generating noise for testing, and calculating PSNR metrics.
 * * Associated research: "Development and application of a computer program for evaluating 
 * image processing quality based on convolution research" (2025).
 */
public class ImageConvolutionApp extends JFrame {
    
    // UI Components
    private JLabel originalImageLabel;
    private JLabel processedImageLabel;
    private JComboBox<String> filterComboBox;
    private JLabel psnrLabel;
    private JTextPane kernelTextPane; // Displays the current matrix values
    private DefaultStyledDocument styledDoc;
    
    // Image Data Buffers
    private BufferedImage originalImage;  // Currently loaded (and potentially noisy) image
    private BufferedImage initialImage;   // Clean backup of the loaded file for resetting
    private BufferedImage processedImage; // Result of the convolution
    
    // State and Configuration
    private double zoomFactor = 1.0;
    private final Map<String, float[]> filterKernels;          // Stores kernel data
    private final Map<String, String> displayToKernelKeyMap;   // Maps UI names to internal keys
    private float[] currentKernel;
    private int currentKernelSize;
    private String lastSelectedFilter;
    private Random random = new Random();

    public ImageConvolutionApp() {
        super("Image Convolution Research Tool");
        
        // Initialize standard filters
        filterKernels = initializeFilterKernels();
        displayToKernelKeyMap = initializeDisplayToKernelKeyMap();
        
        // Set default filter (Blur)
        currentKernel = filterKernels.get("Blur").clone();
        currentKernelSize = (int) Math.sqrt(currentKernel.length);
        lastSelectedFilter = "Blur";
        
        setupUserInterface();
    }

    /**
     * Defines the standard 3x3 convolution kernels used in the application.
     */
    private Map<String, float[]> initializeFilterKernels() {
        Map<String, float[]> kernels = new HashMap<>();
        // Sharpening kernel
        kernels.put("Sharpen", new float[]{0f, -1.5f, 0f, -1.5f, 7f, -1.5f, 0f, -1.5f, 0f});
        // Box Blur (Average)
        kernels.put("Blur", new float[]{1f/9f, 1f/9f, 1f/9f, 1f/9f, 1f/9f, 1f/9f, 1f/9f, 1f/9f, 1f/9f});
        // Edge Detection (Laplacian)
        kernels.put("Edge Detection", new float[]{-1f, -1f, -1f, -1f, 8f, -1f, -1f, -1f, -1f});
        // Emboss effect
        kernels.put("Emboss", new float[]{-2f, -1f, 0f, -1f, 1f, 1f, 0f, 1f, 2f});
        // Identity kernel (placeholder for custom input)
        kernels.put("Custom", new float[]{0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f});
        return kernels;
    }

    private Map<String, String> initializeDisplayToKernelKeyMap() {
        Map<String, String> map = new HashMap<>();
        map.put("Sharpen", "Sharpen");
        map.put("Blur", "Blur");
        map.put("Edge Detection", "Edge Detection");
        map.put("Emboss", "Emboss");
        map.put("Custom", "Custom");
        return map;
    }

    /**
     * Configures the Swing Layout, Panels, and Action Listeners.
     */
    private void setupUserInterface() {
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(240, 240, 240));

        // --- Image Display Area ---
        originalImageLabel = new JLabel();
        originalImageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        originalImageLabel.setVerticalAlignment(SwingConstants.CENTER);
        processedImageLabel = new JLabel();
        processedImageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        processedImageLabel.setVerticalAlignment(SwingConstants.CENTER);

        JScrollPane originalScroll = createImagePanel(originalImageLabel, "Original Image");
        JScrollPane processedScroll = createImagePanel(processedImageLabel, "Processed Image");

        JPanel imagePanel = new JPanel(new GridLayout(1, 2, 10, 10));
        imagePanel.setBackground(new Color(240, 240, 240));
        imagePanel.add(originalScroll);
        imagePanel.add(processedScroll);
        add(imagePanel, BorderLayout.CENTER);

        // --- Top Control Panel ---
        JPanel controlPanel = new JPanel(new BorderLayout(10, 10));
        controlPanel.setBackground(new Color(220, 220, 220));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topControls.setBackground(new Color(220, 220, 220));

        topControls.add(new JLabel("Filter:"));
        filterComboBox = new JComboBox<>(new String[]{"Sharpen", "Blur", "Edge Detection", "Emboss", "Custom"});
        filterComboBox.setSelectedItem("Blur");
        filterComboBox.setPreferredSize(new Dimension(150, 30));
        
        // Filter Selection Listener
        filterComboBox.addActionListener(e -> {
            String selectedFilter = (String) filterComboBox.getSelectedItem();
            String kernelKey = displayToKernelKeyMap.get(selectedFilter);
            
            if ("Custom".equals(selectedFilter)) {
                showCustomKernelDialog();
            } else if (kernelKey != null) {
                lastSelectedFilter = selectedFilter;
                currentKernel = filterKernels.get(kernelKey).clone();
                currentKernelSize = (int) Math.sqrt(currentKernel.length);
                applyConvolutionFilter();
            } else {
                JOptionPane.showMessageDialog(this, "Error: Selected filter not found.", "Filter Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        topControls.add(filterComboBox);

        // Zoom Controls
        JButton zoomInButton = createStyledButton("Zoom In");
        zoomInButton.addActionListener(e -> {
            zoomFactor *= 1.2;
            refreshImageDisplay();
        });
        topControls.add(zoomInButton);

        JButton zoomOutButton = createStyledButton("Zoom Out");
        zoomOutButton.addActionListener(e -> {
            zoomFactor /= 1.2;
            if (zoomFactor < 0.1) zoomFactor = 0.1;
            refreshImageDisplay();
        });
        topControls.add(zoomOutButton);

        JButton resetZoomButton = createStyledButton("Reset Zoom");
        resetZoomButton.addActionListener(e -> {
            zoomFactor = 1.0;
            refreshImageDisplay();
        });
        topControls.add(resetZoomButton);

        // Noise Controls
        JButton gaussianNoiseButton = createStyledButton("Add Gaussian Noise");
        gaussianNoiseButton.addActionListener(e -> addGaussianNoise());
        topControls.add(gaussianNoiseButton);

        JButton saltPepperNoiseButton = createStyledButton("Add Salt & Pepper");
        saltPepperNoiseButton.addActionListener(e -> addSaltAndPepperNoise());
        topControls.add(saltPepperNoiseButton);

        JButton resetNoiseButton = createStyledButton("Reset Image");
        resetNoiseButton.addActionListener(e -> resetNoise());
        topControls.add(resetNoiseButton);

        // PSNR Display
        psnrLabel = new JLabel("PSNR: N/A");
        topControls.add(psnrLabel);

        controlPanel.add(topControls, BorderLayout.NORTH);

        // --- Kernel Visualization Panel ---
        JPanel kernelPanel = new JPanel(new BorderLayout(5, 5));
        kernelPanel.setBackground(new Color(220, 220, 220));

        styledDoc = new DefaultStyledDocument();
        kernelTextPane = new JTextPane(styledDoc);
        kernelTextPane.setEditable(false);
        kernelTextPane.setBackground(new Color(255, 255, 255));
        kernelTextPane.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        kernelTextPane.setContentType("text/html");

        JScrollPane kernelScroll = new JScrollPane(kernelTextPane);
        kernelPanel.add(kernelScroll, BorderLayout.CENTER);
        controlPanel.add(kernelPanel, BorderLayout.CENTER);

        // --- Bottom Load Button ---
        JButton loadButton = createStyledButton("Load Image");
        loadButton.addActionListener(e -> loadImageFile());
        JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        southPanel.setBackground(new Color(220, 220, 220));
        southPanel.add(loadButton);
        add(southPanel, BorderLayout.SOUTH);

        add(controlPanel, BorderLayout.NORTH);

        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setVisible(true);

        applyConvolutionFilter();
    }

    private JScrollPane createImagePanel(JLabel label, String title) {
        JScrollPane scrollPane = new JScrollPane(label);
        scrollPane.setBorder(BorderFactory.createTitledBorder(title));
        scrollPane.getViewport().setBackground(new Color(230, 230, 230));
        return scrollPane;
    }

    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(new Color(100, 149, 237)); // Cornflower Blue
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.PLAIN, 16));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        return button;
    }

    /**
     * Adds Gaussian noise to the current original image.
     * Iterates through pixels and modifies RGB channels based on a normal distribution.
     */
    private void addGaussianNoise() {
        if (originalImage == null) {
            JOptionPane.showMessageDialog(this, "Please load an image first.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BufferedImage noisyImage = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), originalImage.getType());
        Raster raster = originalImage.getRaster();
        int numBands = raster.getNumBands();
        double sigma = 25.0; // Standard deviation for noise

        for (int y = 0; y < originalImage.getHeight(); y++) {
            for (int x = 0; x < originalImage.getWidth(); x++) {
                int[] pixel = new int[numBands];
                for (int b = 0; b < numBands; b++) {
                    double value = raster.getSample(x, y, b) + random.nextGaussian() * sigma;
                    pixel[b] = Math.max(0, Math.min(255, (int) Math.round(value))); // Clamp to 0-255
                }
                if (numBands == 4) {
                    int argb = (pixel[3] << 24) | (pixel[0] << 16) | (pixel[1] << 8) | pixel[2];
                    noisyImage.setRGB(x, y, argb);
                } else {
                    int rgb = (pixel[0] << 16) | (pixel[1] << 8) | pixel[2];
                    noisyImage.setRGB(x, y, rgb);
                }
            }
        }
        originalImage = noisyImage;
        applyConvolutionFilter(); // Re-apply current filter to the new noisy image
    }

    /**
     * Adds Salt and Pepper noise (impulse noise).
     * Randomly sets pixels to pure white (salt) or pure black (pepper).
     */
    private void addSaltAndPepperNoise() {
        if (originalImage == null) {
            JOptionPane.showMessageDialog(this, "Please load an image first.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BufferedImage noisyImage = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), originalImage.getType());
        Raster raster = originalImage.getRaster();
        int numBands = raster.getNumBands();
        double noiseRatio = 0.05; // 5% of pixels affected

        for (int y = 0; y < originalImage.getHeight(); y++) {
            for (int x = 0; x < originalImage.getWidth(); x++) {
                int[] pixel = new int[numBands];
                raster.getPixel(x, y, pixel);
                
                if (random.nextDouble() < noiseRatio) {
                    boolean isSalt = random.nextBoolean();
                    for (int b = 0; b < Math.min(3, numBands); b++) {
                        pixel[b] = isSalt ? 255 : 0;
                    }
                }
                
                if (numBands == 4) {
                    int argb = (pixel[3] << 24) | (pixel[0] << 16) | (pixel[1] << 8) | pixel[2];
                    noisyImage.setRGB(x, y, argb);
                } else {
                    int rgb = (pixel[0] << 16) | (pixel[1] << 8) | pixel[2];
                    noisyImage.setRGB(x, y, rgb);
                }
            }
        }
        originalImage = noisyImage;
        applyConvolutionFilter();
    }

    /**
     * Resets the active image to the initially loaded state, removing any generated noise.
     */
    private void resetNoise() {
        if (initialImage == null) {
            JOptionPane.showMessageDialog(this, "No image to reset.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        originalImage = new BufferedImage(initialImage.getWidth(), initialImage.getHeight(), initialImage.getType());
        Graphics2D g2d = originalImage.createGraphics();
        g2d.drawImage(initialImage, 0, 0, null);
        g2d.dispose();
        applyConvolutionFilter();
    }

    /**
     * Opens a modal dialog allowing the user to define a custom convolution matrix.
     * Supports arbitrary sizes (e.g., 3x3, 5x5).
     */
    private void showCustomKernelDialog() {
        JDialog dialog = new JDialog(this, "Custom Kernel Editor", true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().setBackground(new Color(230, 230, 230));

        float[] customKernelData = filterKernels.get("Custom");
        final int initialSize = (int) Math.sqrt(customKernelData.length);

        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        inputPanel.setBackground(new Color(230, 230, 230));
        inputPanel.add(new JLabel("Matrix Size (e.g., 3 for 3x3):"));
        JTextField localKernelSizeField = new JTextField(String.valueOf(initialSize), 3);
        inputPanel.add(localKernelSizeField);
        dialog.add(inputPanel, BorderLayout.NORTH);

        JPanel gridPanel = new JPanel();
        gridPanel.setBackground(new Color(230, 230, 230));
        JTextField[][] kernelFields = new JTextField[initialSize][initialSize];
        updateKernelGrid(gridPanel, kernelFields, initialSize, customKernelData);
        dialog.add(new JScrollPane(gridPanel), BorderLayout.CENTER);

        // Helper class to manage state within lambdas
        class KernelState {
            JTextField[][] fields;
            int size;
            KernelState(JTextField[][] fields, int size) {
                this.fields = fields;
                this.size = size;
            }
        }
        final KernelState kernelState = new KernelState(kernelFields, initialSize);

        // Handle resizing of the matrix grid
        localKernelSizeField.addActionListener(e -> {
            try {
                int newSize = Integer.parseInt(localKernelSizeField.getText().trim());
                if (newSize < 1 || newSize > 5 || newSize % 2 == 0) {
                    JOptionPane.showMessageDialog(dialog, "Size must be an odd positive number (1-5).", "Size Error", JOptionPane.ERROR_MESSAGE);
                    localKernelSizeField.setText(String.valueOf(kernelState.size));
                    return;
                }

                if (newSize == kernelState.size) return;

                float[] newKernelData = new float[newSize * newSize];
                for (int i = 0; i < newKernelData.length; i++) newKernelData[i] = 0f;
                if (newSize > 0) newKernelData[(newSize * newSize) / 2] = 1f; // Default identity center

                JTextField[][] newKernelFieldsArray = new JTextField[newSize][newSize];
                updateKernelGrid(gridPanel, newKernelFieldsArray, newSize, newKernelData);

                kernelState.fields = newKernelFieldsArray;
                kernelState.size = newSize;
                dialog.pack();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Invalid format.", "Format Error", JOptionPane.ERROR_MESSAGE);
                localKernelSizeField.setText(String.valueOf(kernelState.size));
            }
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(new Color(220, 220, 220));
        JButton applyButton = createStyledButton("Apply");
        applyButton.addActionListener(e -> {
            if (parseAndApplyCustomKernel(kernelState.fields, kernelState.size)) {
                dialog.dispose();
                lastSelectedFilter = "Custom";
            }
        });

        JButton resetButton = createStyledButton("Reset");
        resetButton.addActionListener(e -> {
            int currentDialogSize = kernelState.size;
            float[] defaultCustomKernel = new float[currentDialogSize * currentDialogSize];
            for (int i = 0; i < defaultCustomKernel.length; i++) defaultCustomKernel[i] = 0f;
            if (currentDialogSize > 0) defaultCustomKernel[(currentDialogSize * currentDialogSize) / 2] = 1f;
            updateKernelGrid(gridPanel, kernelState.fields, currentDialogSize, defaultCustomKernel);
        });

        JButton cancelButton = createStyledButton("Cancel");
        cancelButton.addActionListener(e -> {
            filterComboBox.setSelectedItem(lastSelectedFilter);
            dialog.dispose();
        });

        buttonPanel.add(applyButton);
        buttonPanel.add(resetButton);
        buttonPanel.add(cancelButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setMinimumSize(new Dimension(400, 300));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateKernelGrid(JPanel gridPanel, JTextField[][] kernelFields, int size, float[] kernelData) {
        gridPanel.removeAll();
        gridPanel.setLayout(new GridLayout(size, size, 5, 5));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                float value = 0.0f;
                if (kernelData != null && (i * size + j < kernelData.length)) {
                    value = kernelData[i * size + j];
                }
                String displayValue = (value == (int) value) ? String.valueOf((int) value) : String.format("%.2f", value);

                if (kernelFields[i] == null) kernelFields[i] = new JTextField[size];
                kernelFields[i][j] = new JTextField(displayValue, 4);
                kernelFields[i][j].setHorizontalAlignment(JTextField.CENTER);
                gridPanel.add(kernelFields[i][j]);
            }
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    /**
     * Parses the values from the custom kernel dialog and updates the application state.
     */
    private boolean parseAndApplyCustomKernel(JTextField[][] kernelFields, int newKernelSize) {
        if (newKernelSize < 1 || newKernelSize > 5 || newKernelSize % 2 == 0) {
            JOptionPane.showMessageDialog(this, "Invalid matrix size. Must be odd (1-5).", "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }

        float[] newKernelData = new float[newKernelSize * newKernelSize];
        for (int i = 0; i < newKernelSize; i++) {
            for (int j = 0; j < newKernelSize; j++) {
                try {
                    String valueStr = kernelFields[i][j].getText().trim();
                    if (valueStr.isEmpty()) valueStr = "0.0";
                    float val = Float.parseFloat(valueStr);
                    if (Float.isNaN(val) || Float.isInfinite(val)) {
                        JOptionPane.showMessageDialog(this, "Matrix value must be a valid number.", "Input Error", JOptionPane.ERROR_MESSAGE);
                        kernelFields[i][j].requestFocus();
                        return false;
                    }
                    newKernelData[i * newKernelSize + j] = val;
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid number format: " + kernelFields[i][j].getText(), "Format Error", JOptionPane.ERROR_MESSAGE);
                    kernelFields[i][j].requestFocus();
                    return false;
                }
            }
        }

        currentKernel = newKernelData.clone();
        currentKernelSize = newKernelSize;
        filterKernels.put("Custom", newKernelData.clone());
        applyConvolutionFilter();
        return true;
    }

    private void updateKernelDisplay() {
        if (currentKernel == null || currentKernelSize <= 0 || currentKernel.length != currentKernelSize * currentKernelSize) {
            kernelTextPane.setText("<html><body style='background-color:white; padding:5px; color:red; text-align:center;'>Error: Invalid Kernel Data</body></html>");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family: Courier New, monospace; font-size: 12px; background-color:white; text-align:center;'>");
        sb.append("<div style='border:1px solid #4A90E2; padding:8px; margin: 5px auto; background-color:#f0f8ff; max-width:200px; display:inline-block; text-align:left;'>");
        sb.append("<p style='color:#000080; font-weight:bold; text-align:center; margin-bottom:5px;'>Current Matrix:</p>");
        sb.append("<table style='margin:0 auto; border-collapse:collapse; text-align:right;'>");

        for (int i = 0; i < currentKernelSize; i++) {
            sb.append("<tr>");
            for (int j = 0; j < currentKernelSize; j++) {
                float value = currentKernel[i * currentKernelSize + j];
                String displayValue = (value == (int) value) ? String.valueOf((int) value) : String.format("%.2f", value);
                sb.append("<td style='padding: 2px 5px; border: 1px solid #ccc;'>").append(displayValue).append("</td>");
            }
            sb.append("</tr>");
        }
        sb.append("</table></div></body></html>");

        kernelTextPane.setText(sb.toString());
    }

    /**
     * Loads an image file using JFileChooser.
     * Ensures the image is converted to TYPE_INT_ARGB for consistent processing.
     */
    private void loadImageFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images", "jpg", "jpeg", "png", "bmp", "gif"));
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File selectedFile = fileChooser.getSelectedFile();
                originalImage = ImageIO.read(selectedFile);
                if (originalImage == null) {
                    JOptionPane.showMessageDialog(this, "Error: Cannot load image. Check file format.", "Load Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                System.out.println("Image loaded successfully: " + selectedFile.getAbsolutePath());
                
                // Normalize image type to avoid issues with custom types or missing alpha channels
                if (originalImage.getType() == 0 || originalImage.getType() == BufferedImage.TYPE_CUSTOM) {
                    BufferedImage convertedImg = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g2d = convertedImg.createGraphics();
                    g2d.drawImage(originalImage, 0, 0, null);
                    g2d.dispose();
                    originalImage = convertedImg;
                    System.out.println("Image converted to TYPE_INT_ARGB");
                }
                
                initialImage = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), originalImage.getType());
                Graphics2D g2dInitial = initialImage.createGraphics();
                g2dInitial.drawImage(originalImage, 0, 0, null);
                g2dInitial.dispose();
                
                zoomFactor = 1.0;
                applyConvolutionFilter();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "IO Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                originalImage = null;
                initialImage = null;
                applyConvolutionFilter();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Unexpected error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                originalImage = null;
                initialImage = null;
                applyConvolutionFilter();
            }
        }
    }

    /**
     * Core Algorithm: Applies the convolution kernel to the image.
     * * Process:
     * 1. Iterates over every pixel in the image.
     * 2. For each pixel, iterates over the kernel matrix (neighboring pixels).
     * 3. Handles boundary conditions using mirroring (reflecting edges).
     * 4. Accumulates the weighted sum for Red, Green, and Blue channels.
     * 5. Normalizes and clamps the result to valid byte ranges (0-255).
     * 6. Updates the processed image buffer and recalculates PSNR.
     */
    private void applyConvolutionFilter() {
        if (currentKernel == null || currentKernelSize <= 0 || currentKernel.length != currentKernelSize * currentKernelSize) {
            JOptionPane.showMessageDialog(this, "Invalid convolution kernel.", "Kernel Error", JOptionPane.WARNING_MESSAGE);
            processedImage = null;
        } else if (originalImage != null) {
            int width = originalImage.getWidth();
            int height = originalImage.getHeight();
            int imageType = originalImage.getType();
            
            if (imageType == 0 || imageType == BufferedImage.TYPE_CUSTOM) {
                imageType = originalImage.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
            }
            if (processedImage == null || processedImage.getWidth() != width || processedImage.getHeight() != height || processedImage.getType() != imageType) {
                processedImage = new BufferedImage(width, height, imageType);
            }

            Raster originalRaster = originalImage.getRaster();
            int numBands = originalRaster.getNumBands();
            boolean hasAlpha = originalImage.getColorModel().hasAlpha() && numBands == 4;

            // Loop through image height (Y)
            for (int y = 0; y < height; y++) {
                // Loop through image width (X)
                for (int x = 0; x < width; x++) {
                    float red = 0, green = 0, blue = 0;
                    float kernelSum = 0;

                    // Inner loop: Convolution (sliding window)
                    for (int ky = 0; ky < currentKernelSize; ky++) {
                        for (int kx = 0; kx < currentKernelSize; kx++) {
                            // Calculate neighbor coordinates
                            int imageX = x + (kx - currentKernelSize / 2);
                            int imageY = y + (ky - currentKernelSize / 2);

                            // Boundary Handling: Mirroring / Reflection
                            if (imageX < 0) imageX = -imageX;
                            if (imageY < 0) imageY = -imageY;
                            if (imageX >= width) imageX = 2 * width - 1 - imageX;
                            if (imageY >= height) imageY = 2 * height - 1 - imageY;

                            int kernelIndex = ky * currentKernelSize + kx;
                            float kernelValue = currentKernel[kernelIndex];

                            // Accumulate weighted values
                            red += kernelValue * (originalRaster.getSample(imageX, imageY, 0) & 0xff);
                            green += kernelValue * (originalRaster.getSample(imageX, imageY, 1) & 0xff);
                            blue += kernelValue * (originalRaster.getSample(imageX, imageY, 2) & 0xff);
                            kernelSum += kernelValue;
                        }
                    }

                    // Normalize intensity if needed (e.g., for Blur)
                    if (kernelSum != 0) {
                        red /= kernelSum;
                        green /= kernelSum;
                        blue /= kernelSum;
                    }

                    // Clamp values to [0, 255]
                    red = Math.max(0, Math.min(255, red));
                    green = Math.max(0, Math.min(255, green));
                    blue = Math.max(0, Math.min(255, blue));

                    // Set pixel value
                    if (hasAlpha) {
                        int alpha = originalRaster.getSample(x, y, 3);
                        int argb = (alpha << 24) | ((int)red << 16) | ((int)green << 8) | (int)blue;
                        processedImage.setRGB(x, y, argb);
                    } else {
                        int rgb = ((int)red << 16) | ((int)green << 8) | (int)blue;
                        processedImage.setRGB(x, y, rgb);
                    }
                }
            }
        } else {
            processedImage = null;
        }

        // Update Quality Metrics (PSNR)
        if (originalImage != null && processedImage != null) {
            double psnr = calculatePSNR(originalImage, processedImage);
            psnrLabel.setText(Double.isInfinite(psnr) ? "PSNR: ∞ dB" : String.format("PSNR: %.2f dB", psnr));
        } else {
            psnrLabel.setText("PSNR: N/A");
        }

        updateKernelDisplay();
        refreshImageDisplay();
    }

    /**
     * Calculates PSNR (Peak Signal-to-Noise Ratio).
     * Used to objectively measure the quality difference between the original and processed image.
     * * Formula: 10 * log10(MAX^2 / MSE)
     * Where MSE is the Mean Squared Error between the two images.
     */
    private double calculatePSNR(BufferedImage original, BufferedImage processed) {
        if (original.getWidth() != processed.getWidth() || original.getHeight() != processed.getHeight()) {
            System.err.println("PSNR calculation error: Image dimensions mismatch.");
            return 0;
        }

        int width = original.getWidth();
        int height = original.getHeight();
        Raster originalRaster = original.getRaster();
        Raster processedRaster = processed.getRaster();
        int numBands = originalRaster.getNumBands();

        double totalMSE = 0;
        int bandsToAverage = 0;

        for (int b = 0; b < numBands; b++) {
            boolean isAlpha = false;
            // Skip alpha channel for PSNR calculation
            if (original.getColorModel().hasAlpha()) {
                if (numBands > original.getColorModel().getNumColorComponents() &&
                        b >= original.getColorModel().getNumColorComponents()) {
                    isAlpha = true;
                }
            }

            if (isAlpha) {
                continue;
            }

            double sumSqDiff = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int valOrig = originalRaster.getSample(x, y, b);
                    int valProc = processedRaster.getSample(x, y, b);
                    double diff = valOrig - valProc;
                    sumSqDiff += diff * diff;
                }
            }
            totalMSE += sumSqDiff / (width * height);
            bandsToAverage++;
        }

        if (bandsToAverage == 0) {
            return Double.POSITIVE_INFINITY;
        }

        double meanMSE = totalMSE / bandsToAverage;

        if (meanMSE == 0) {
            return Double.POSITIVE_INFINITY; // Images are identical
        }

        double maxPixelValue = 255.0;
        return 10 * Math.log10((maxPixelValue * maxPixelValue) / meanMSE);
    }

    /**
     * Refreshes the UI JLabels with the current images, applying scaling/zoom.
     */
    private void refreshImageDisplay() {
        if (originalImage != null) {
            BufferedImage scaledOriginal = resizeImage(originalImage, zoomFactor);
            originalImageLabel.setIcon(new ImageIcon(scaledOriginal));
            originalImageLabel.setText(null);
        } else {
            originalImageLabel.setIcon(null);
            originalImageLabel.setText("No Image Loaded");
        }

        if (processedImage != null && originalImage != null) {
            BufferedImage scaledProcessed = resizeImage(processedImage, zoomFactor);
            processedImageLabel.setIcon(new ImageIcon(scaledProcessed));
            processedImageLabel.setText(null);
        } else {
            processedImageLabel.setIcon(null);
            if (originalImage != null) {
                processedImageLabel.setText("Processing failed or pending");
            } else {
                processedImageLabel.setText("No Image Loaded");
            }
        }

        // Force Swing to re-layout scroll panes
        if (originalImageLabel.getParent() instanceof JViewport && originalImageLabel.getParent().getParent() instanceof JScrollPane) {
            JScrollPane scrollPane = (JScrollPane) originalImageLabel.getParent().getParent();
            scrollPane.revalidate();
            scrollPane.repaint();
        }
        if (processedImageLabel.getParent() instanceof JViewport && processedImageLabel.getParent().getParent() instanceof JScrollPane) {
            JScrollPane scrollPane = (JScrollPane) processedImageLabel.getParent().getParent();
            scrollPane.revalidate();
            scrollPane.repaint();
        }
    }

    /**
     * Resizes a BufferedImage for display purposes using Bilinear Interpolation.
     */
    private BufferedImage resizeImage(BufferedImage source, double scale) {
        if (scale <= 0) scale = 1.0;
        int scaledWidth = Math.max(1, (int) (source.getWidth() * scale));
        int scaledHeight = Math.max(1, (int) (source.getHeight() * scale));

        int type = (source.getTransparency() == Transparency.OPAQUE) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        if (source.getType() != 0 && source.getType() != BufferedImage.TYPE_CUSTOM) {
            type = source.getType();
        }

        BufferedImage resizedImage = new BufferedImage(scaledWidth, scaledHeight, type);
        Graphics2D g2d = resizedImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(source, 0, 0, scaledWidth, scaledHeight, null);
        g2d.dispose();
        return resizedImage;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ImageConvolutionApp());
    }
}
