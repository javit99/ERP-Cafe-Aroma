document.addEventListener('DOMContentLoaded',()=>{
  const form=document.querySelector('[data-product-form]');
  if(form){form.addEventListener('submit',()=>{const button=form.querySelector('button[type=submit]');if(form.checkValidity()){button.disabled=true;button.textContent='Guardando…';}});}
});
