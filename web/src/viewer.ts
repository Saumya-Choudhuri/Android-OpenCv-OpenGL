const SAMPLE_FRAME_BASE64 =
  "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAHgAAAB4CAIAAACneeO5AAAACXBIWXMAAAsTAAALEwEAmpwYAAACv0lEQVR4nO2bQVHDQBSEtxA3gAcIAAcIABwgABwgABwgABwgAAcIABwQTo94ppIqhzyapMI2vlA38nSxrdbidK4USsYeNvt3u9T0nfrLz3Y0JVpaz6RtWLpmjHtkobaN6D2PfYZ7R6pujISiFDUFxIr05oig3NbS1RyCBjIhF6kKIhxCB3sI5IAucs5cjoxOYD65gis6pynwkRVK5zsxqcqAKeCzjuY4xXHzkwmo7aX6ixkmKuuNHYsYAGdivgLPgAvrn8Z64Kbjsggq09uXBJgp7wa9u0edPFpKnzGWx/ju0RduCMsZ/HXXAUPI0C7hPwrKyYVJBDzKzbwB0wvzA0jduCMcN0w390H0matgZFODdgNpTiFqouBZhOiCkCmDYomYuoFkEVQ0gJY0wZ0pQKCIFpLYB9hFgiiuXBcgUpciKgJGdwNwp0K0gSxqg3hXgCSq0DpDqPEw24BygttYwcmBHQYaWV7kDwHIomrABuEkg6CYOtJkA1QLJsbgLzKqAO0saAJ+l4I2URyB4Ei5IQf3LXYhIwrKyEkVJBDzGwvd0C0gRzqgnih4LtAyqAJ0pQLaA4gZo4gFsMghEzg2jSFAx8pQBGYS0BoJYBoCWBqA9gWgxgabAaAlsGoDWBqBFgagxgag1gagxgbQWgLYNoNYGoNYHoMIGoNYG0FoC2DaGWkGLwZ5qAz6Ch12yvDqOiiMHDL/95B2S/bjdKkhZk90un0nLBKBPXn1HULICwhf66A1VpzwuNFuIBqmoeZaZX6mE6oPD58Ll35H0TADaBrZEcD3gjKhsR4ADG7n2AFDzy83H8XTur2qxGn8pY/+BXexdFv+DE5jB0tUG2RgxABwgABwgABwgABwgAAcIABwgABwgABwgABwjgHfBA7T8e1koAAAAASUVORK5CYII=";

type FrameStats = {
  fps: number;
  resolution: string;
  updatedAt: Date;
};

const stats: FrameStats = {
  fps: 0,
  resolution: "1280 x 720",
  updatedAt: new Date(),
};

const frameImg = document.getElementById("processed-frame") as HTMLImageElement;
const fpsLabel = document.getElementById("fps-value") as HTMLSpanElement;
const resolutionLabel = document.getElementById("resolution-value") as HTMLSpanElement;
const timestampLabel = document.getElementById("timestamp-value") as HTMLSpanElement;

function renderFrame(): void {
  frameImg.src = SAMPLE_FRAME_BASE64;
  frameImg.alt = "Processed edge frame";
}

function updateStats(): void {
  stats.fps = 15 + Math.round(Math.random() * 5);
  stats.updatedAt = new Date();
  fpsLabel.textContent = `${stats.fps}`;
  resolutionLabel.textContent = stats.resolution;
  timestampLabel.textContent = stats.updatedAt.toLocaleTimeString();
}

document.addEventListener("DOMContentLoaded", () => {
  renderFrame();
  updateStats();
  setInterval(updateStats, 2000);
});

export {};
