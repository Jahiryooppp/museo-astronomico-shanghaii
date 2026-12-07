
for (const formulario of document.querySelectorAll("form[data-coincidencia]")) {

    const clave = formulario.elements.namedItem(formulario.dataset.coincidencia);

    const confirmacion = formulario.elements.namedItem("confirmacion");

    const validar = () => {

        confirmacion.setCustomValidity(
            clave.value === confirmacion.value
                ? ""
                : "Las contraseñas deben coincidir."
        );

    };

    clave.addEventListener("input", validar);

    confirmacion.addEventListener("input", validar);

}


for (const formulario of document.querySelectorAll("form[data-confirmar]")) {

    formulario.addEventListener("submit", (evento) => {

        if (!window.confirm(formulario.dataset.confirmar)) {

            evento.preventDefault();

        }

    });

}


const botonMenu = document.querySelector("button[data-menu]");

if (botonMenu) {

    const menu = document.querySelector(botonMenu.dataset.menu);

    botonMenu.addEventListener("click", () => {

        const abierto = menu.classList.toggle("show");

        botonMenu.setAttribute(
            "aria-expanded",
            String(abierto)
        );

        botonMenu.setAttribute(
            "aria-label",
            abierto ? "Cerrar menú" : "Abrir menú"
        );

    });

}

const archivoImagen = document.querySelector("#imagenArchivo");
if (archivoImagen) {
  const vista = document.querySelector("#vistaImagen");
  const nombre = document.querySelector("#nombreImagen");
  const imagenAnterior = vista.getAttribute("src");
  let urlTemporal;

  archivoImagen.addEventListener("change", () => {
    if (urlTemporal) {
      URL.revokeObjectURL(urlTemporal);
      urlTemporal = undefined;
    }
    const archivo = archivoImagen.files[0];
    nombre.textContent = archivo?.name ?? "";
    archivoImagen.setCustomValidity(archivo?.size > 5 * 1024 * 1024
      ? "La imagen debe pesar como máximo 5 MB."
      : "");
    if (archivo && !archivoImagen.validationMessage) {
      urlTemporal = URL.createObjectURL(archivo);
      vista.src = urlTemporal;
      vista.hidden = false;
    } else if (imagenAnterior) {
      vista.src = imagenAnterior;
      vista.hidden = false;
    } else {
      vista.removeAttribute("src");
      vista.hidden = true;
    }
  });
}
