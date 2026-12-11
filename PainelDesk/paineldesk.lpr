program paineldesk;

{$mode objfpc}{$H+}

uses
  {$IFDEF UNIX}
  cthreads,
  {$ENDIF}
  {$IFDEF HASAMIGA}
  athreads,
  {$ENDIF}
  Interfaces, // this includes the LCL widgetset
  Forms, uIdioma, ringwatch, indylaz, lnetvisual, main, setmain, funcoes, toolsfalar
  { you can add units after this };

{$R *.res}

begin
  RequireDerivedFormResource:=True;
  Application.Scaled:=True;
  Application.Initialize;
  CarregarIdiomaInicial('pt');
  Application.CreateForm(Tfrmmain, frmmain);
  Application.Run;
end.

