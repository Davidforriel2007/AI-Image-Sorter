const folderInput = document.getElementById('folderInput');
const filesInput = document.getElementById('filesInput');
const folderButton = document.getElementById('folderButton');
const filesButton = document.getElementById('filesButton');
const dropzone = document.getElementById('dropzone');
const clearButton = document.getElementById('clearButton');
const selectionLine = document.getElementById('selectionLine');
const selectionLabel = document.getElementById('selectionLabel');
const categoriesInput = document.getElementById('categoriesInput');
const sortButton = document.getElementById('sortButton');
const sortButtonText = document.getElementById('sortButtonText');
const imageCount = document.getElementById('imageCount');
const emptyGallery = document.getElementById('emptyGallery');
const imageGrid = document.getElementById('imageGrid');
const galleryToolbar = document.getElementById('galleryToolbar');
const filterList = document.getElementById('filterList');
const downloadButton = document.getElementById('downloadButton');
const resultStrip = document.getElementById('resultStrip');
const resultTitle = document.getElementById('resultTitle');
const resultDetail = document.getElementById('resultDetail');
const previewDialog = document.getElementById('previewDialog');
const previewImage = document.getElementById('previewImage');
const previewName = document.getElementById('previewName');
const previewCategory = document.getElementById('previewCategory');
const toast = document.getElementById('toast');

let selectedFiles = [];
let previewUrls = [];
let sortedItems = null;
let activeCategory = 'all';
let busy = false;
let toastTimer;

function supported(file) {
  return /\.(jpe?g|png)$/i.test(file.name);
}

function notify(message) {
  toast.textContent = message;
  toast.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { toast.hidden = true; }, 5500);
}

function releasePreviews() {
  previewUrls.forEach(URL.revokeObjectURL);
  previewUrls = [];
}

function selectFiles(files) {
  if (busy) return;
  const accepted = Array.from(files).filter(supported);
  if (!accepted.length) {
    notify('Choose JPG or PNG images to continue.');
    return;
  }
  releasePreviews();
  selectedFiles = accepted;
  sortedItems = null;
  activeCategory = 'all';
  selectionLabel.textContent = `${accepted.length} image${accepted.length === 1 ? '' : 's'} selected`;
  selectionLine.hidden = false;
  sortButton.disabled = false;
  resultStrip.hidden = true;
  downloadButton.hidden = true;
  galleryToolbar.hidden = true;
  renderGallery();
  document.getElementById('workspace').scrollIntoView({behavior: 'smooth', block: 'start'});
}

function createCard(item) {
  const card = document.createElement('button');
  card.type = 'button';
  card.className = 'image-card';
  card.setAttribute('aria-label', `Preview ${item.name}${item.category ? ` in ${item.category}` : ''}`);
  const image = document.createElement('img');
  image.src = item.url;
  image.alt = '';
  image.loading = 'lazy';
  const info = document.createElement('span');
  info.className = 'card-info';
  const name = document.createElement('strong');
  name.textContent = item.name;
  info.append(name);
  if (item.category) {
    const category = document.createElement('span');
    category.textContent = item.category;
    info.append(category);
  }
  card.append(image, info);
  card.addEventListener('click', () => {
    previewImage.src = item.url;
    previewImage.alt = item.name;
    previewName.textContent = item.name;
    previewCategory.textContent = item.category || 'Selected image';
    previewDialog.showModal();
  });
  return card;
}

function renderGallery() {
  imageGrid.replaceChildren();
  let items;
  if (sortedItems) {
    items = activeCategory === 'all'
      ? sortedItems
      : sortedItems.filter(item => item.category === activeCategory);
  } else {
    items = selectedFiles.map(file => {
      const url = URL.createObjectURL(file);
      previewUrls.push(url);
      return {name: file.name, url};
    });
  }
  imageCount.textContent = `${items.length} IMAGE${items.length === 1 ? '' : 'S'}`;
  emptyGallery.hidden = items.length > 0;
  imageGrid.hidden = items.length === 0;
  items.forEach(item => imageGrid.append(createCard(item)));
  if (sortedItems && !items.length) {
    emptyGallery.querySelector('h3').textContent = 'No images in this group.';
    emptyGallery.querySelector('p').textContent = 'Try another category above.';
  }
}

function renderFilters(categories) {
  filterList.replaceChildren();
  const names = ['all', ...Object.keys(categories)];
  names.forEach(name => {
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `filter-chip${activeCategory === name ? ' active' : ''}`;
    chip.textContent = name === 'all' ? `All ${sortedItems.length}` : `${name} ${categories[name]}`;
    chip.addEventListener('click', () => {
      activeCategory = name;
      renderFilters(categories);
      renderGallery();
    });
    filterList.append(chip);
  });
}

async function sortImages() {
  if (busy || !selectedFiles.length) return;
  busy = true;
  sortButton.disabled = true;
  sortButtonText.textContent = 'Sorting your images…';
  resultStrip.hidden = false;
  resultTitle.textContent = 'Looking through your images…';
  resultDetail.textContent = 'The AI model may take longer on its first run.';
  const form = new FormData();
  selectedFiles.forEach(file => form.append('images', file, file.webkitRelativePath || file.name));
  form.append('categories', categoriesInput.value);
  try {
    const response = await fetch('/api/sort', {method: 'POST', body: form});
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || 'Sorting failed.');
    releasePreviews();
    sortedItems = data.items;
    activeCategory = 'all';
    renderFilters(data.categories);
    galleryToolbar.hidden = false;
    downloadButton.href = data.downloadUrl;
    downloadButton.hidden = false;
    resultTitle.textContent = `${data.copied} image${data.copied === 1 ? '' : 's'} organized`;
    resultDetail.textContent = data.skipped
      ? `${data.skipped} could not be classified and were skipped. Saved to ${data.outputPath}`
      : `All ${data.found} images sorted. Saved to ${data.outputPath}`;
    renderGallery();
  } catch (error) {
    resultStrip.hidden = true;
    notify(error.message || 'Sorting failed.');
  } finally {
    busy = false;
    sortButton.disabled = !selectedFiles.length;
    sortButtonText.textContent = 'Sort my images';
  }
}

folderButton.addEventListener('click', event => { event.stopPropagation(); folderInput.click(); });
filesButton.addEventListener('click', event => { event.stopPropagation(); filesInput.click(); });
dropzone.addEventListener('click', event => {
  if (event.target.closest('button')) return;
  folderInput.click();
});
dropzone.addEventListener('keydown', event => {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault();
    folderInput.click();
  }
});
folderInput.addEventListener('change', () => { selectFiles(folderInput.files); folderInput.value = ''; });
filesInput.addEventListener('change', () => { selectFiles(filesInput.files); filesInput.value = ''; });
['dragenter', 'dragover'].forEach(type => dropzone.addEventListener(type, event => {
  event.preventDefault();
  dropzone.classList.add('dragover');
}));
['dragleave', 'drop'].forEach(type => dropzone.addEventListener(type, event => {
  event.preventDefault();
  dropzone.classList.remove('dragover');
}));
dropzone.addEventListener('drop', event => selectFiles(event.dataTransfer.files));
clearButton.addEventListener('click', () => {
  releasePreviews();
  selectedFiles = [];
  sortedItems = null;
  activeCategory = 'all';
  selectionLabel.textContent = '';
  selectionLine.hidden = true;
  sortButton.disabled = true;
  galleryToolbar.hidden = true;
  downloadButton.hidden = true;
  resultStrip.hidden = true;
  emptyGallery.querySelector('h3').textContent = 'A space for everything.';
  emptyGallery.querySelector('p').textContent = 'Your images will appear here once you choose a folder.';
  renderGallery();
});
sortButton.addEventListener('click', sortImages);
document.getElementById('closePreview').addEventListener('click', () => previewDialog.close());
previewDialog.addEventListener('click', event => {
  if (event.target === previewDialog) previewDialog.close();
});
