program Fila;

{$mode objfpc}{$H+}

uses
  {$IFDEF UNIX}{$IFDEF UseCThreads}
  cthreads,
  {$ENDIF}{$ENDIF}
  Interfaces, // this includes the LCL widgetset
  Forms, uIdioma, menu, fortes324forlaz, LazSerialPort, rxnew, indylaz, lnetvisual,
  Impressao, main, log, registro, imp_ELGINI9, imp_generico, imp_qr203, splash,
  cupom, impressao2, toolsfalar, hint
  { you can add units after this };

{$R *.res}

begin
  Application.Scaled:=True;
  RequireDerivedFormResource:=True;
  Application.Initialize;
  CarregarIdiomaInicial('pt');
  Application.CreateForm(Tfrmmain, frmmain);
  Application.Run;
end.

