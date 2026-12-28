package app.novamouse;

interface IInjector {
    void destroy() = 16777114; // kode wajib Shizuku
    String start(String profileJson, int width, int height) = 1;
}
