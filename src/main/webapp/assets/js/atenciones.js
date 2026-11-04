(() => {
    const form = document.querySelector("[data-atencion-form]");
    if (!form) return;

    const picker = form.querySelector("[data-picker]");
    const treatment = picker.querySelector("select");
    const quantity = picker.querySelector("input");
    const appointment = form.elements.cita;
    const preview = form.querySelector("#atencion-cita-preview");
    const announcement = form.querySelector("[data-announcement]");
    const rows = Array.from(form.querySelectorAll(".atencion-line"));
    const currency = new Intl.NumberFormat("es-PE", { style: "currency", currency: "PEN" });
    const maxCents = 9999999999n;

    function amount(cents) {
        return cents > maxCents ? "Fuera de rango" : currency.format(Number(cents) / 100);
    }

    function update() {
        let total = 0n;
        let complete = true;
        for (const row of rows) {
            const input = row.querySelector('[name="cantidad"]');
            const valid = !row.hidden && input.value !== "" && input.validity.valid;
            const cents = valid
                ? BigInt(Math.round(Number(row.dataset.price) * 100)) * BigInt(input.valueAsNumber)
                : 0n;
            row.querySelector("[data-subtotal]").textContent = valid ? amount(cents) : "—";
            complete &&= row.hidden || valid;
            total += cents;
        }
        form.querySelector("[data-total]").textContent = complete ? amount(total) : "—";
        form.querySelector("[data-empty]").hidden = rows.some(row => !row.hidden);
        for (const option of treatment.options) {
            option.disabled = rows.some(row => row.dataset.id === option.value && !row.hidden);
        }
    }

    function toggleRow(row, visible) {
        row.hidden = !visible;
        for (const field of row.querySelectorAll("input")) field.disabled = !visible;
    }

    function updateAppointment() {
        preview.hidden = !appointment.value;
        preview.textContent = appointment.value ? appointment.selectedOptions[0].textContent.trim() : "";
    }

    picker.hidden = false;
    form.querySelector("[data-total-container]").hidden = false;
    form.querySelector("[data-line-hint]").hidden = true;
    for (const row of rows) {
        const input = row.querySelector('[name="cantidad"]');
        const remove = row.querySelector("[data-remove]");
        input.required = true;
        row.querySelector("[data-estimate]").hidden = false;
        remove.hidden = false;
        toggleRow(row, input.value !== "");
        input.addEventListener("input", update);
        remove.addEventListener("click", () => {
            input.value = "";
            toggleRow(row, false);
            update();
            announcement.textContent = "Tratamiento retirado.";
            treatment.focus();
        });
    }

    picker.querySelector("[data-add]").addEventListener("click", () => {
        if (!treatment.value) {
            announcement.textContent = "Selecciona un tratamiento activo.";
            treatment.focus();
            return;
        }
        if (quantity.value === "") {
            quantity.focus();
            announcement.textContent = "Indica una cantidad entera positiva.";
            return;
        }
        if (!quantity.reportValidity()) return;
        const row = rows.find(item => item.dataset.id === treatment.value && item.hidden);
        if (!row) return;
        const input = row.querySelector('[name="cantidad"]');
        input.value = quantity.value;
        toggleRow(row, true);
        treatment.value = "";
        quantity.value = "1";
        update();
        announcement.textContent = "Tratamiento añadido.";
        input.focus();
    });

    appointment.addEventListener("change", updateAppointment);
    form.addEventListener("submit", event => {
        if (rows.every(row => row.hidden)) {
            event.preventDefault();
            announcement.textContent = "Añade al menos un tratamiento antes de registrar.";
            treatment.focus();
        } else if (!window.confirm("¿Registrar la atención? La cita cambiará a ATENDIDA.")) {
            event.preventDefault();
        }
    });
    updateAppointment();
    update();
})();

