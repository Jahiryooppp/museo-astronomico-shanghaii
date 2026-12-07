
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
