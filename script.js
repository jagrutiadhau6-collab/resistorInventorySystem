
let inventory = [];



async function loadData() {

    try {

        let response = await fetch("/api/inventory");

        if (!response.ok) {
            throw new Error("Unable to load inventory");
        }

        inventory = await response.json();

        if (!Array.isArray(inventory)) {
            throw new Error("Invalid inventory data");
        }

      
        document.getElementById("total").innerText =
            inventory.length;

      
        let totalQuantity = 0;

        inventory.forEach(r => {

            totalQuantity += Number(r.quantityNumber) || 0;

        });

        document.getElementById("quantity").innerText =
            totalQuantity;

        loadDropdowns();

        document.getElementById("records").innerHTML = "";

        document.getElementById("matching").innerText = "0";

        document.getElementById("message").innerText =
            "Search for a resistor to display its details.";

    }

    catch (error) {

        console.log(error);

        document.getElementById("message").innerText =
            "Unable to load records. Check Java server and CSV file.";

    }
}



function loadDropdowns() {

    let categories = [
        ...new Set(inventory.map(r => r.category))
    ];

    let packages = [
        ...new Set(inventory.map(r => r.package))
    ];

    let categorySelect = document.getElementById("category");

    let packageSelect = document.getElementById("package");

    categorySelect.options.length = 1;

    packageSelect.options.length = 1;

    categories.forEach(item => {

        if (!item) return;

        let option = document.createElement("option");

        option.value = item;

        option.textContent = item;

        categorySelect.appendChild(option);

    });

    packages.forEach(item => {

        if (!item) return;

        let option = document.createElement("option");

        option.value = item;

        option.textContent = item;

        packageSelect.appendChild(option);

    });

}


function parseOhms(value) {

    let text = String(value || "").toUpperCase().trim();

  
    text = text.replace(/\([^)]*\)/g, "");

    let comma = text.indexOf(",");

    if (comma >= 0) {
        text = text.substring(0, comma);
    }

 
    text = text.replace(/OHM\s*(?:SIGN(?:ED)?|SYMBOL)/g, "");

    text = text.replace(/OHMS?/g, "");

    text = text.replace(/[ΩΩ]/g, "");

    text = text.replace(/\s+/g, "");

    if (text === "" || text === "-") {
        return null;
    }

   
    let match = text.match(/^(\d+)([KMRE])(\d+)$/);

    if (match) {

        let number = Number(match[1] + "." + match[3]);

        if (match[2] === "K") number *= 1000;

        if (match[2] === "M") number *= 1000000;

        return number;
    }

  
    if (/[ER]$/.test(text)) {
        text = text.substring(0, text.length - 1);
    }

  
    match = text.match(/^(\d+(?:\.\d+)?)([KM])?$/);

    if (!match) {
        return null;
    }

    let number = Number(match[1]);

    if (match[2] === "K") number *= 1000;

    if (match[2] === "M") number *= 1000000;

    return Number.isFinite(number) ? number : null;
}



function searchResistors() {

    let value = document.getElementById("search")
        .value.trim();

    let searchOhms = parseOhms(value);

    let category = document.getElementById("category").value;

    let pack = document.getElementById("package").value;

   
    if (value === "" && category === "" && pack === "") {

        document.getElementById("records").innerHTML = "";

        document.getElementById("matching").innerText = "0";

        document.getElementById("message").innerText =
            "Please enter a resistor value or select a filter.";

        return;
    }

    
    let result = inventory.filter(r => {

        let valueMatch = false;

        if (value === "") {

            valueMatch = true;

        } else if (searchOhms !== null) {

            let csvOhms = parseOhms(r.value);

            valueMatch =
                csvOhms !== null &&
                Math.abs(searchOhms - csvOhms) < 0.000001;

        } else {

            // Text search in original CSV fields
            let fields = [
                r.uniqueCode,
                r.category,
                r.package,
                r.value,
                r.location,
                r.quantity,
                r.datasheetUrl
            ];

            valueMatch = fields.some(item =>
                String(item || "").toLowerCase()
                    .includes(value.toLowerCase())
            );
        }

        return (
            valueMatch &&
            (category === "" || r.category === category) &&
            (pack === "" || r.package === pack)
        );

    });

    showRecords(result);
}


function showRecords(data) {

    let table = document.getElementById("records");

    table.innerHTML = "";

    document.getElementById("matching").innerText =
        data.length;

    if (data.length === 0) {

        document.getElementById("message").innerText =
            "No matching record found.";

        return;
    }

    document.getElementById("message").innerText =
        "Matching records found: " + data.length;

    data.forEach(r => {

        let row = document.createElement("tr");

       
        let values = [
            r.uniqueCode,
            r.category,
            r.package,
            r.value,
            r.location,
            r.quantity
        ];

        values.forEach(item => {

            let cell = document.createElement("td");

            cell.textContent =
                item === "" || item == null ? "-" : item;

            row.appendChild(cell);

        });

   
        let cell = document.createElement("td");

        let url = String(r.datasheetUrl || "").trim();

        if (/^https?:\/\//i.test(url)) {

            let link = document.createElement("a");

            link.href = url;

            link.textContent = url;

            link.target = "_blank";

            link.rel = "noopener noreferrer";

            cell.appendChild(link);

        } else {

            cell.textContent = url || "-";

        }

        row.appendChild(cell);

        table.appendChild(row);

    });
}


function resetSearch() {

    document.getElementById("search").value = "";

    document.getElementById("category").value = "";

    document.getElementById("package").value = "";

    document.getElementById("records").innerHTML = "";

    document.getElementById("matching").innerText = "0";

    document.getElementById("message").innerText =
        "Search for a resistor to display its details.";

}


// Start application
function startApplication() {

    document.getElementById("search")
        .addEventListener("input", searchResistors);

    document.getElementById("category")
        .addEventListener("change", searchResistors);

    document.getElementById("package")
        .addEventListener("change", searchResistors);

    loadData();

}


if (document.readyState === "loading") {

    document.addEventListener("DOMContentLoaded", startApplication);

} else {

    startApplication();

}





