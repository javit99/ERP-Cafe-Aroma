const appPassword=process.env.TEST_APP_PASSWORD||process.env.APP_PASSWORD;
if(!appPassword)throw new Error('Defina TEST_APP_PASSWORD o APP_PASSWORD para la prueba local.');
const {chromium}=require('playwright');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'..'),results=[];fs.mkdirSync(path.join(root,'artifacts'),{recursive:true});
const check=(app,name)=>{results.push({application:app,test:name,result:'APROBADO'});console.log(app+': '+name);};
(async()=>{
 const browser=await chromium.launch({headless:true,...(process.env.BROWSER_EXECUTABLE?{executablePath:process.env.BROWSER_EXECUTABLE}:{})});
 try{
  for(const port of (process.env.TEST_PORTS||'8080').split(',').map(Number)){
   const app=port===8080?'spring':'servlets';
   const out=path.join(root,'artifacts/capturas',app);fs.mkdirSync(out,{recursive:true});
   const context=await browser.newContext({viewport:{width:1365,height:900}});
   const page=await context.newPage(),base='http://127.0.0.1:'+port;
   const capture=async name=>{await page.screenshot({path:path.join(out,name+'.png'),fullPage:true});};
   const newForm=async()=>{await page.goto(base+'/productos');await page.getByRole('link',{name:'+ Nuevo producto',exact:true}).click();await page.locator('#name').waitFor();};
   const fill=async(code='EV-PRUEBA',name='Café especial de la casa')=>{
    await page.locator('#code').fill(code);await page.locator('#name').fill(name);
    await page.locator('#categoryId').selectOption({label:'Bebidas'});await page.locator('#unit').selectOption('unidad');
    await page.locator('#price').fill('15000.50');await page.locator('#minimumStock').fill('3');
    await page.locator('#description').fill('Café tostado de la casa. Presentación individual.');
   };
   await page.goto(base+'/productos');assert.ok(page.url().includes('/login'));check(app,'Redirección de acceso anónimo');
   await capture('01_acceso');await page.locator('#email').fill('admin@cafearoma.co');await page.locator('#password').fill(appPassword);
   await page.getByRole('button',{name:'Ingresar',exact:true}).click();await page.getByRole('heading',{name:'Productos',exact:true}).waitFor();
   check(app,'Inicio de sesión y catálogo desde JDBC');await capture('02_catalogo');
   await newForm();await fill();await capture('03_nuevo');
   await page.getByRole('button',{name:'Guardar producto',exact:true}).click();
   let row=page.getByRole('row').filter({hasText:'EV-PRUEBA'});await row.waitFor();assert.ok((await row.innerText()).includes('15000.50'));
   check(app,'Inserción de producto e inventario');await capture('04_creado');
   await row.getByRole('link',{name:'Editar',exact:true}).click();await page.locator('#name').fill('Café especial premium');await page.locator('#price').fill('16000');
   await page.getByRole('button',{name:'Guardar producto',exact:true}).click();row=page.getByRole('row').filter({hasText:'EV-PRUEBA'});await row.waitFor();
   assert.ok((await row.innerText()).includes('16000.00'));check(app,'Actualización y persistencia de precio');await capture('05_editado');
   await page.locator('#q').fill('EV-PRUEBA');await page.getByRole('button',{name:'Buscar',exact:true}).click();assert.equal(await page.locator('tbody tr').count(),1);check(app,'Consulta filtrada');await capture('06_busqueda');
   await page.reload();assert.equal(await page.locator('tbody tr').count(),1);check(app,'Persistencia después de recargar');
   await newForm();await fill('P-001');await page.getByRole('button',{name:'Guardar producto',exact:true}).click();await page.getByRole('alert').waitFor();check(app,'Código duplicado rechazado');await capture('07_duplicado');
   const validations=[
    ['08_nombre_vacio','name','',null,'El nombre requiere'],
    ['09_precio_negativo','price','-10',null,'El precio debe estar'],
    ['10_decimales','price','12.345',null,'El precio debe estar'],
    ['11_longitud','name','N'.repeat(101),'maxlength','El nombre requiere'],
    ['12_codigo_invalido','code','COD@01',null,'El código requiere'],
   ];
   for(const [name,field,value,remove,message] of validations){
    await newForm();await fill('VALIDA-01');await page.locator('form[data-product-form]').evaluate(f=>f.noValidate=true);
    if(remove)await page.locator('#'+field).evaluate((e,a)=>e.removeAttribute(a),remove);
    await page.locator('#'+field).fill(value);await page.getByRole('button',{name:'Guardar producto',exact:true}).click();
    await page.getByRole('alert').waitFor();assert.ok((await page.getByRole('alert').innerText()).includes(message));check(app,name.slice(3));await capture(name);
   }
   await page.goto(base+'/productos?from=2026-02-30');await page.getByRole('alert').waitFor();check(app,'Fecha imposible rechazada en servidor');await capture('13_fecha_invalida');
   await page.goto(base+'/productos?from=2026-10-30&to=2026-01-01');assert.ok((await page.getByRole('alert').innerText()).includes('inicial'));check(app,'Rango de fechas invertido rechazado');await capture('14_rango_fechas');
   await newForm();await fill('TXT-SEGURO','Café Ñandú & Té <especial>');await page.getByRole('button',{name:'Guardar producto',exact:true}).click();
   row=page.getByRole('row').filter({hasText:'TXT-SEGURO'});await row.waitFor();assert.ok((await row.innerText()).includes('<especial>'));assert.equal(await row.locator('especial,img,script').count(),0);check(app,'Texto Unicode y HTML escapado');await capture('15_texto_seguro');
   await row.getByRole('link',{name:'Eliminar',exact:true}).click();await page.getByRole('button',{name:'Confirmar eliminación',exact:true}).click();
   await page.goto(base+'/productos');row=page.getByRole('row').filter({hasText:'EV-PRUEBA'});await row.getByRole('link',{name:'Eliminar',exact:true}).click();await capture('16_confirmar_eliminar');
   await page.getByRole('button',{name:'Confirmar eliminación',exact:true}).click();await page.getByRole('heading',{name:'Productos',exact:true}).waitFor();assert.equal(await page.getByRole('row').filter({hasText:'EV-PRUEBA'}).count(),0);check(app,'Eliminación confirmada y consulta final');await capture('17_eliminado');
   const missingCsrf=await context.request.post(base+(port===8080?'/productos':'/productos'),{form:{action:'delete',id:'1'}});assert.equal(missingCsrf.status(),403);check(app,'POST sin token CSRF rechazado');
   const overflow=await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth);assert.equal(overflow,false);check(app,'Diseño escritorio sin desbordamiento');
   await page.setViewportSize({width:390,height:844});await page.goto(base+'/productos');await page.getByRole('heading',{name:'Productos',exact:true}).waitFor();await capture('18_movil');assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth),false);check(app,'Diseño móvil sin desbordamiento');
   await context.close();
   const employee=await browser.newContext(),p=await employee.newPage();await p.goto(base+'/login');await p.locator('#email').fill('empleado@cafearoma.co');await p.locator('#password').fill(appPassword);await p.getByRole('button',{name:'Ingresar',exact:true}).click();
   const denied=await p.goto(base+'/productos');assert.equal(denied.status(),403);await p.screenshot({path:path.join(out,'19_rol_restringido.png')});check(app,'Rol empleado sin acceso administrativo');await employee.close();
  }

 }finally{await browser.close();fs.writeFileSync(path.join(root,'artifacts/browser-results.json'),JSON.stringify(results,null,2));}
 console.log('TOTAL: '+results.length+' comprobaciones aprobadas');
})().catch(e=>{console.error(e);process.exitCode=1;});
