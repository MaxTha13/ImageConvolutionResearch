# Image Convolution Research Tool

A Java Swing application developed for researching image processing algorithms using convolution matrices (kernels). This software allows for real-time visualization of filtering processes, noise analysis, and PSNR quality assessment.

## Scientific Publication

This software is the practical implementation of the research presented in the following article:

> **Title:** [Development and application of a computer program for evaluating image processing quality based on convolution research](https://oeipt.vntu.edu.ua/index.php/oeipt/article/view/783)
> *(Розробка та застосування комп'ютерної програми для оцінки якості обробки зображень на основі дослідження згорток)*
> **Journal:** Optoelectronic Information-Power Technologies
> **Year:** 2025
> **URL:** [Read Article](https://oeipt.vntu.edu.ua/index.php/oeipt/article/view/783/715)

## Features

* **Convolution Filters:** Built-in kernels for Sharpening, Blurring, Edge Detection, and Embossing.
* **Custom Kernel Editor:** UI for defining custom 3x3 or 5x5 convolution matrices.
* **Noise Simulation:** Algorithms to add Gaussian and Salt-and-Pepper noise.
* **Quality Metrics:** Real-time calculation of **PSNR** (Peak Signal-to-Noise Ratio).
* **Visualization:** Zoom and pan capabilities for pixel-level analysis.

## Usage

### Prerequisites
* Java Development Kit (JDK) 8 or higher.

### Launch
1. Compile the source code:
   ```bash
   javac src/ImageConvolutionApp.java
   
2. Run the application:
   ```bash
   java -cp src ImageConvolutionApp

## Citation

If you use this code or findings in your research, please cite:

```bibtex
@article{Tsarenko2025,
  title = {Розробка та застосування комп’ютерної програми для оцінки якості обробки зображень на основі дослідження згорток},
  author = {MAKSYM TSARENKO, ARTUR PARTEKA, MYKOLA LAVROV,  YOSYP BILYNSKY},
  journal = {Optoelectronic Information-Power Technologies},
  volume = {49},
  number = {1},
  pages = {64--71},
  year = {2025},
  publisher = {Vinnytsia National Technical University},
  doi = {10.31649/1681-7893-2025-49-1-64-71},
  url = {https://oeipt.vntu.edu.ua/index.php/oeipt/article/view/783}
}