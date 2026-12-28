// UC-011: a link in a post to an image file opens the image in a pop-over. The link is marked at build
// time (data-image-viewer, see Markup.java) and keeps its address, so without this script, or opened in a new tab,
// it simply shows the image. The pop-over is a native modal <dialog>: the browser keeps the focus inside it and closes
// it on Escape; this script adds the close button, a click next to the image, and the focus back on the link. A tall
// image scrolls within the pop-over (main.css).
(function () {
  var links = document.querySelectorAll("a[data-image-viewer]");
  if (!links.length || typeof HTMLDialogElement !== "function") {
    return;
  }

  var dialog = document.createElement("dialog");
  dialog.className = "image-viewer";
  dialog.innerHTML =
    '<button type="button" class="image-viewer-close" data-image-viewer-close autofocus>' +
    '<span aria-hidden="true">&times;</span><span class="sr-only">Sluit de afbeelding</span></button>' +
    '<img class="image-viewer-image" decoding="async" alt="" />';
  dialog.setAttribute("aria-hidden", "true");
  document.body.appendChild(dialog);

  var image = dialog.querySelector("img");
  var opener = null;

  function open(link) {
    opener = link;
    image.src = link.getAttribute("href");
    image.alt = link.dataset.imageAlt || "";
    image.width = Number(link.dataset.imageWidth) || 0;
    image.height = Number(link.dataset.imageHeight) || 0;
    dialog.setAttribute("aria-label", image.alt);
    dialog.removeAttribute("aria-hidden");
    dialog.showModal();
    dialog.scrollTop = 0; // a tall image starts at its top, also when opened again
    dialog.querySelector("[data-image-viewer-close]").focus();
  }

  Array.prototype.forEach.call(links, function (link) {
    link.addEventListener("click", function (event) {
      // Ctrl, Cmd, Shift or the middle button: the Reader asked for a new tab or window (A1).
      if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) {
        return;
      }
      event.preventDefault();
      open(link);
    });
  });

  dialog.addEventListener("click", function (event) {
    // The close button, or the dialog itself: the backdrop and the margin around the image.
    if (event.target === dialog || event.target.closest("[data-image-viewer-close]")) {
      dialog.close();
    }
  });

  // The focus is on the close button, which stays fixed in the window, so the browser would scroll the page behind
  // instead of the pop-over: scroll the pop-over with the usual keys (WCAG 2.1.1). Space is left to the button.
  dialog.addEventListener("keydown", function (event) {
    var page = dialog.clientHeight * 0.9;
    var by = { ArrowDown: 40, ArrowUp: -40, PageDown: page, PageUp: -page }[event.key];
    if (event.key === "Home") {
      dialog.scrollTo({ top: 0 });
    } else if (event.key === "End") {
      dialog.scrollTo({ top: dialog.scrollHeight });
    } else if (by) {
      dialog.scrollBy({ top: by });
    } else {
      return;
    }
    event.preventDefault();
  });

  dialog.addEventListener("close", function () {
    image.removeAttribute("src");
    image.alt = "";
    dialog.setAttribute("aria-hidden", "true");
    if (opener) {
      opener.focus();
      opener = null;
    }
  });
})();
